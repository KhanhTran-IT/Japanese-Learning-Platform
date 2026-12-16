#!/usr/bin/env node
/**
 * ==============================================================================
 * Production Hot-Path Load Test — Japanese Learning Platform CI Pipeline
 *
 * Keeps existing public endpoint checks and expands to isolated authenticated
 * student flows:
 *   Public:
 *     - GET /actuator/health
 *     - GET /api/health
 *     - GET /api/v1/courses?page=0&size=10
 *     - GET /api/v1/courses/{slug}/curriculum?page=0&size=50
 *   Authenticated Student:
 *     - POST /api/auth/login
 *     - POST /api/auth/refresh-token
 *     - GET /api/users/me/progress (Dashboard Progress)
 *     - GET /api/users/me/courses/paged?page=0&size=10 (My Courses)
 *     - POST /api/v1/lessons/{id}/progress (Lesson Progress)
 *     - GET /api/v1/lessons/{id}/quizzes (Quiz Discovery)
 *     - GET /api/v1/users/me/quiz-attempts?page=0&size=10 (Quiz History)
 *
 * Measures:
 *   - Overall & per-endpoint p50, p95, p99 latency, throughput, error rate
 *   - Database connection-pool pressure (HikariCP active/pending/timeout/max)
 *   - Redis availability & ping latency (where available)
 *
 * Outputs:
 *   - reports/load-test-report.json
 *   - reports/load-test-summary.md
 * ==============================================================================
 */

import { writeFileSync, mkdirSync } from 'node:fs';
import { resolve } from 'node:path';
import { performance } from 'node:perf_hooks';
import net from 'node:net';

const BASE_URL = process.env.TARGET_URL || 'http://localhost:8080';
const CONCURRENCY = parseInt(process.env.LOAD_CONCURRENCY || '10', 10);
const TOTAL_REQUESTS = parseInt(process.env.LOAD_TOTAL_REQUESTS || '220', 10);
const OUTPUT_DIR = process.env.OUTPUT_DIR || 'reports';
const LOAD_PROFILE = (process.env.LOAD_PROFILE || 'mixed').toLowerCase(); // 'mixed' | 'public-only'

// Isolated test credentials (never production accounts)
const STUDENT_COUNT = Math.max(CONCURRENCY, parseInt(process.env.PERF_STUDENT_COUNT || String(CONCURRENCY), 10));
const STUDENT_PASSWORD = process.env.PERF_STUDENT_PASSWORD || 'PerfLoadTest@123!';
const ADMIN_EMAIL = process.env.PERF_ADMIN_EMAIL || '';
const ADMIN_PASSWORD = process.env.PERF_ADMIN_PASSWORD || '';
const ALLOW_REMOTE_SEED = process.env.PERF_ALLOW_REMOTE_SEED === 'true';

// Optional explicit targets
const EXPLICIT_COURSE_SLUG = process.env.PERF_COURSE_SLUG || '';
const EXPLICIT_LESSON_ID = process.env.PERF_LESSON_ID || '';

// Redis probe config
const REDIS_HOST = process.env.REDIS_HOST || '127.0.0.1';
const REDIS_PORT = parseInt(process.env.REDIS_PORT || '6379', 10);

// SLA Thresholds
const SLA_MAX_P95_MS = parseFloat(process.env.SLA_MAX_P95_MS || '300');
const SLA_MAX_P99_MS = parseFloat(process.env.SLA_MAX_P99_MS || '600');
const SLA_MAX_ERROR_RATE_PCT = parseFloat(process.env.SLA_MAX_ERROR_RATE_PCT || '0.0');
const SLA_MAX_DB_POOL_TIMEOUTS = parseFloat(process.env.SLA_MAX_DB_POOL_TIMEOUTS || '0');

// Production safety guard: never seed or mutate non-local targets unless explicitly allowed
function assertSafeTarget(targetUrl) {
  const parsed = new URL(targetUrl);
  const host = parsed.hostname.toLowerCase();
  const isLocal = host === 'localhost' || host === '127.0.0.1' || host === '::1';
  if (!isLocal && LOAD_PROFILE !== 'public-only' && !ALLOW_REMOTE_SEED) {
    console.error(`REFUSING to run mutating/seeding load test against non-local target '${targetUrl}'. Set PERF_ALLOW_REMOTE_SEED=true or LOAD_PROFILE=public-only.`);
    process.exit(1);
  }
}

assertSafeTarget(BASE_URL);

function extractCookieValue(setCookieHeader, cookieName) {
  if (!setCookieHeader) return null;
  const headers = Array.isArray(setCookieHeader) ? setCookieHeader : [setCookieHeader];
  for (const h of headers) {
    const match = h.match(new RegExp(`(?:^|;\\s*)${cookieName}=([^;]+)`));
    if (match) return match[1];
  }
  return null;
}

function getSetCookies(res) {
  if (typeof res.headers.getSetCookie === 'function') {
    return res.headers.getSetCookie();
  }
  const raw = res.headers.get('set-cookie');
  return raw ? [raw] : [];
}

async function fetchJson(path, options = {}) {
  const res = await fetch(`${BASE_URL}${path}`, {
    ...options,
    signal: AbortSignal.timeout(10000),
  });
  const text = await res.text();
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = null;
  }
  return { res, json, text };
}

async function probeHikariMetrics() {
  const metricNames = [
    'hikaricp.connections.active',
    'hikaricp.connections.pending',
    'hikaricp.connections.timeout',
    'hikaricp.connections.max',
  ];
  const result = { available: false };
  for (const name of metricNames) {
    try {
      const { res, json } = await fetchJson(`/actuator/metrics/${name}`);
      if (res.ok && json?.measurements?.length > 0) {
        result.available = true;
        result[name] = json.measurements[0].value;
      }
    } catch {
      // Metrics endpoint may be restricted
    }
  }
  return result;
}

async function probeRedis() {
  const started = performance.now();
  // 1. Check /actuator/health for redis component if exposed
  let actuatorRedisStatus = null;
  try {
    const { res, json } = await fetchJson('/actuator/health');
    if (res.ok && json?.components?.redis) {
      actuatorRedisStatus = json.components.redis.status || 'UNKNOWN';
    }
  } catch {
    // ignore
  }

  // 2. Direct TCP RESP PING probe
  const tcpProbe = await new Promise((resolveProbe) => {
    const socket = net.createConnection({ host: REDIS_HOST, port: REDIS_PORT });
    let settled = false;
    const done = (payload) => {
      if (!settled) {
        settled = true;
        socket.destroy();
        resolveProbe(payload);
      }
    };
    socket.setTimeout(1500);
    socket.on('connect', () => {
      socket.write('*1\r\n$4\r\nPING\r\n');
    });
    socket.on('data', (buf) => {
      const reply = buf.toString('utf8').trim();
      done({
        available: reply.includes('PONG'),
        pingLatencyMs: Number((performance.now() - started).toFixed(2)),
        reply,
      });
    });
    socket.on('timeout', () => done({ available: false, error: 'timeout' }));
    socket.on('error', (err) => done({ available: false, error: err.code || err.message }));
  });

  return {
    host: `${REDIS_HOST}:${REDIS_PORT}`,
    actuatorStatus: actuatorRedisStatus,
    ...tcpProbe,
  };
}

async function discoverOrSeedCourseContext() {
  let courseId = null;
  let courseSlug = EXPLICIT_COURSE_SLUG || null;
  let lessonId = EXPLICIT_LESSON_ID || null;

  if (!courseSlug) {
    try {
      const { res, json } = await fetchJson('/api/v1/courses?courseType=FREE&page=0&size=10');
      const content = json?.result?.content || [];
      if (res.ok && content.length > 0) {
        courseId = content[0].id;
        courseSlug = content[0].slug;
      }
    } catch {
      // ignore
    }
  } else {
    try {
      const { res, json } = await fetchJson(`/api/v1/courses/${courseSlug}`);
      if (res.ok && json?.result?.id) {
        courseId = json.result.id;
        lessonId = lessonId || json.result.firstLessonId || null;
      }
    } catch {
      // ignore
    }
  }

  // If no free course exists and admin credentials were explicitly provided for CI seeding, create one
  if (!courseSlug && ADMIN_EMAIL && ADMIN_PASSWORD) {
    try {
      const loginRes = await fetchJson('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: ADMIN_EMAIL, password: ADMIN_PASSWORD }),
      });
      const adminToken = loginRes.json?.result?.accessToken;
      if (loginRes.res.ok && adminToken) {
        const suffix = Date.now();
        const createCourseRes = await fetchJson('/api/v1/admin/courses', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${adminToken}`,
          },
          body: JSON.stringify({
            title: `CI Load Test Course ${suffix}`,
            shortDescription: 'Isolated course for CI hot-path load testing',
            description: 'Isolated course for CI hot-path load testing',
            level: 'N5',
            courseType: 'FREE',
            originalPrice: 0,
            salePrice: 0,
          }),
        });
        const createdCourse = createCourseRes.json?.result;
        if (createCourseRes.res.ok && createdCourse?.id) {
          courseId = createdCourse.id;
          courseSlug = createdCourse.slug;

          const secRes = await fetchJson(`/api/v1/admin/courses/${courseId}/sections`, {
            method: 'POST',
            headers: {
              'Content-Type': 'application/json',
              'Authorization': `Bearer ${adminToken}`,
            },
            body: JSON.stringify({ title: 'CI Section 1', description: 'Section 1', sortOrder: 1 }),
          });
          const sectionId = secRes.json?.result?.id;
          if (sectionId) {
            await fetchJson(`/api/v1/admin/sections/${sectionId}`, {
              method: 'PUT',
              headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${adminToken}`,
              },
              body: JSON.stringify({
                title: 'CI Section 1',
                description: 'Section 1',
                sortOrder: 1,
                status: 'PUBLISHED',
              }),
            });

            const lessonRes = await fetchJson(`/api/v1/admin/sections/${sectionId}/lessons`, {
              method: 'POST',
              headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${adminToken}`,
              },
              body: JSON.stringify({
                title: 'CI Lesson 1',
                content: 'Isolated CI lesson content',
                durationMinutes: 5,
                sortOrder: 1,
                isPreview: true,
              }),
            });
            lessonId = lessonRes.json?.result?.id || null;
            if (lessonId) {
              await fetchJson(`/api/v1/admin/lessons/${lessonId}`, {
                method: 'PUT',
                headers: {
                  'Content-Type': 'application/json',
                  'Authorization': `Bearer ${adminToken}`,
                },
                body: JSON.stringify({
                  title: 'CI Lesson 1',
                  content: 'Isolated CI lesson content',
                  durationMinutes: 5,
                  sortOrder: 1,
                  isPreview: true,
                  status: 'PUBLISHED',
                }),
              });
            }
          }
          const publishRes = await fetchJson(`/api/v1/admin/courses/${courseId}/publish`, {
            method: 'PUT',
            headers: { 'Authorization': `Bearer ${adminToken}` },
          });
          if (!publishRes.res.ok) {
            throw new Error(`Failed to publish seeded CI course ${courseId}: HTTP ${publishRes.res.status} ${publishRes.text}`);
          }
        }
      }
    } catch (err) {
      console.warn(`Optional admin course seeding skipped: ${err.message}`);
    }
  }

  if (courseSlug && !lessonId) {
    try {
      const { res, json } = await fetchJson(`/api/v1/courses/${courseSlug}/curriculum?page=0&size=1`);
      if (res.ok && json?.result?.content?.length > 0) {
        lessonId = json.result.content[0].id;
      }
    } catch {
      // ignore
    }
  }

  return { courseId, courseSlug, lessonId };
}

async function seedIsolatedStudents(courseId) {
  const runId = `${Date.now()}-${Math.floor(Math.random() * 10000)}`;
  const sessions = [];

  for (let i = 0; i < STUDENT_COUNT; i++) {
    const email = `perf-student-${runId}-${i}@loadtest.local`;
    const reg = await fetchJson('/api/auth/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        email,
        password: STUDENT_PASSWORD,
        confirmPassword: STUDENT_PASSWORD,
        fullName: `Perf Student ${i}`,
      }),
    });
    if (!reg.res.ok) {
      throw new Error(`Failed to register isolated test student ${email}: HTTP ${reg.res.status} ${reg.text}`);
    }

    const login = await fetchJson('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password: STUDENT_PASSWORD }),
    });
    const accessToken = login.json?.result?.accessToken;
    const refreshCookie = extractCookieValue(getSetCookies(login.res), 'refresh_token');
    if (!login.res.ok || !accessToken || !refreshCookie) {
      throw new Error(`Failed to login isolated test student ${email}: HTTP ${login.res.status} (accessToken=${Boolean(accessToken)}, refreshCookie=${Boolean(refreshCookie)})`);
    }

    if (courseId) {
      const enrollRes = await fetchJson(`/api/v1/courses/${courseId}/enroll`, {
        method: 'POST',
        headers: { 'Authorization': `Bearer ${accessToken}` },
      });
      if (!enrollRes.res.ok) {
        throw new Error(`Failed to enroll isolated test student ${email} in course ${courseId}: HTTP ${enrollRes.res.status} ${enrollRes.text}`);
      }
    }

    sessions.push({
      email,
      password: STUDENT_PASSWORD,
      accessToken,
      refreshCookie,
    });
  }

  return sessions;
}

// Setup phase
const redisInfo = await probeRedis();
const hikariBefore = await probeHikariMetrics();

let courseContext = { courseId: null, courseSlug: null, lessonId: null };
let studentSessions = [];

if (LOAD_PROFILE !== 'public-only') {
  courseContext = await discoverOrSeedCourseContext();
  studentSessions = await seedIsolatedStudents(courseContext.courseId);
}

// Build scenario operations
const operations = [
  {
    name: 'public.actuator_health',
    execute: async () => ({ path: '/actuator/health', method: 'GET' }),
  },
  {
    name: 'public.api_health',
    execute: async () => ({ path: '/api/health', method: 'GET' }),
  },
  {
    name: 'public.courses_list',
    execute: async () => ({ path: '/api/v1/courses?page=0&size=10', method: 'GET' }),
  },
];

if (courseContext.courseSlug) {
  operations.push({
    name: 'public.course_curriculum',
    execute: async () => ({
      path: `/api/v1/courses/${courseContext.courseSlug}/curriculum?page=0&size=50`,
      method: 'GET',
    }),
  });
}

if (LOAD_PROFILE !== 'public-only' && studentSessions.length > 0) {
  operations.push(
    {
      name: 'auth.login',
      execute: async (session) => ({
        path: '/api/auth/login',
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: session.email, password: session.password }),
        onResponse: (res, json) => {
          if (res.ok && json?.result?.accessToken) {
            session.accessToken = json.result.accessToken;
          }
          const nextCookie = extractCookieValue(getSetCookies(res), 'refresh_token');
          if (nextCookie) session.refreshCookie = nextCookie;
        },
      }),
    },
    {
      name: 'auth.refresh_token',
      execute: async (session) => ({
        path: '/api/auth/refresh-token',
        method: 'POST',
        headers: {
          'Cookie': `refresh_token=${session.refreshCookie}`,
        },
        onResponse: (res, json) => {
          if (res.ok && json?.result?.accessToken) {
            session.accessToken = json.result.accessToken;
          }
          const nextCookie = extractCookieValue(getSetCookies(res), 'refresh_token');
          if (nextCookie) session.refreshCookie = nextCookie;
        },
      }),
    },
    {
      name: 'student.dashboard_progress',
      execute: async (session) => ({
        path: '/api/users/me/progress',
        method: 'GET',
        headers: { 'Authorization': `Bearer ${session.accessToken}` },
      }),
    },
    {
      name: 'student.my_courses',
      execute: async (session) => ({
        path: '/api/users/me/courses/paged?page=0&size=10',
        method: 'GET',
        headers: { 'Authorization': `Bearer ${session.accessToken}` },
      }),
    },
    {
      name: 'student.quiz_history',
      execute: async (session) => ({
        path: '/api/v1/users/me/quiz-attempts?page=0&size=10',
        method: 'GET',
        headers: { 'Authorization': `Bearer ${session.accessToken}` },
      }),
    }
  );

  if (courseContext.lessonId) {
    operations.push(
      {
        name: 'student.lesson_progress',
        execute: async (session) => ({
          path: `/api/v1/lessons/${courseContext.lessonId}/progress`,
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${session.accessToken}`,
          },
          body: JSON.stringify({ watchedPercent: 50, isCompleted: false }),
        }),
      },
      {
        name: 'student.quiz_discovery',
        execute: async (session) => ({
          path: `/api/v1/lessons/${courseContext.lessonId}/quizzes`,
          method: 'GET',
          headers: { 'Authorization': `Bearer ${session.accessToken}` },
        }),
      }
    );
  }
}

console.log('==========================================================');
console.log(' Production Hot-Path Load Test — Japanese Learning Platform');
console.log(` Target URL:       ${BASE_URL}`);
console.log(` Profile:          ${LOAD_PROFILE}`);
console.log(` Concurrency:      ${CONCURRENCY} virtual clients`);
console.log(` Total Requests:   ${TOTAL_REQUESTS}`);
console.log(` Seeded Students:  ${studentSessions.length}`);
console.log(` Course/Lesson:    ${courseContext.courseSlug || 'none'} / ${courseContext.lessonId || 'none'}`);
console.log(` Operations (${operations.length}): ${operations.map(o => o.name).join(', ')}`);
console.log(` SLA Thresholds:   p95 <= ${SLA_MAX_P95_MS}ms, p99 <= ${SLA_MAX_P99_MS}ms, errors <= ${SLA_MAX_ERROR_RATE_PCT}%, dbTimeouts <= ${SLA_MAX_DB_POOL_TIMEOUTS}`);
console.log('==========================================================\n');

const allLatencies = [];
const statusCounts = {};
const perEndpoint = {};
let failedRequests = 0;
let requestCounter = 0;
let peakHikariActive = hikariBefore['hikaricp.connections.active'] ?? null;
let peakHikariPending = hikariBefore['hikaricp.connections.pending'] ?? null;

function ensureEndpointBucket(name) {
  if (!perEndpoint[name]) {
    perEndpoint[name] = {
      latencies: [],
      statusCodes: {},
      failed: 0,
    };
  }
  return perEndpoint[name];
}

async function sendRequest(index, workerId) {
  const op = operations[index % operations.length];
  const session = studentSessions.length > 0
    ? studentSessions[workerId % studentSessions.length]
    : null;
  const spec = await op.execute(session);
  const url = `${BASE_URL}${spec.path}`;
  const start = performance.now();
  let status = 0;
  let success = false;

  try {
    const res = await fetch(url, {
      method: spec.method || 'GET',
      headers: {
        'Accept': 'application/json',
        'User-Agent': 'CI-LoadTest-Runner/2.0',
        ...(spec.headers || {}),
      },
      body: spec.body,
      signal: AbortSignal.timeout(10000),
    });
    status = res.status;
    const text = await res.text();
    let json = null;
    try {
      json = text ? JSON.parse(text) : null;
    } catch {
      json = null;
    }
    if (typeof spec.onResponse === 'function') {
      spec.onResponse(res, json);
    }
    success = res.ok;
  } catch {
    status = 0;
    success = false;
  }

  const durationMs = performance.now() - start;
  allLatencies.push(durationMs);
  statusCounts[status] = (statusCounts[status] || 0) + 1;

  const bucket = ensureEndpointBucket(op.name);
  bucket.latencies.push(durationMs);
  bucket.statusCodes[status] = (bucket.statusCodes[status] || 0) + 1;
  if (!success) {
    failedRequests++;
    bucket.failed++;
  }
}

async function runWorker(workerId) {
  while (true) {
    const current = requestCounter++;
    if (current >= TOTAL_REQUESTS) {
      break;
    }
    await sendRequest(current, workerId);
  }
}

// Sample HikariCP pool pressure mid-run
const poolSampler = setInterval(async () => {
  const sample = await probeHikariMetrics();
  if (sample.available) {
    if (typeof sample['hikaricp.connections.active'] === 'number') {
      peakHikariActive = Math.max(peakHikariActive ?? 0, sample['hikaricp.connections.active']);
    }
    if (typeof sample['hikaricp.connections.pending'] === 'number') {
      peakHikariPending = Math.max(peakHikariPending ?? 0, sample['hikaricp.connections.pending']);
    }
  }
}, 500);

const overallStart = performance.now();
const workers = Array.from({ length: CONCURRENCY }, (_, idx) => runWorker(idx));
await Promise.all(workers);
const overallDurationMs = performance.now() - overallStart;
clearInterval(poolSampler);

const hikariAfter = await probeHikariMetrics();

function summarizeLatencies(arr, totalDurationMs, failedCount) {
  const sorted = [...arr].sort((a, b) => a - b);
  const count = sorted.length;
  const sum = sorted.reduce((acc, v) => acc + v, 0);
  const pct = (p) => (count === 0 ? 0 : sorted[Math.min(Math.floor((p / 100) * count), count - 1)]);
  return {
    count,
    successfulRequests: count - failedCount,
    failedRequests: failedCount,
    errorRatePct: count > 0 ? (failedCount / count) * 100 : 0,
    throughputRps: totalDurationMs > 0 ? count / (totalDurationMs / 1000) : 0,
    min: count > 0 ? sorted[0] : 0,
    avg: count > 0 ? sum / count : 0,
    p50: pct(50),
    p90: pct(90),
    p95: pct(95),
    p99: pct(99),
    max: count > 0 ? sorted[count - 1] : 0,
  };
}

const overallSummary = summarizeLatencies(allLatencies, overallDurationMs, failedRequests);
const endpointSummaries = {};
for (const [name, bucket] of Object.entries(perEndpoint)) {
  endpointSummaries[name] = {
    ...summarizeLatencies(bucket.latencies, overallDurationMs, bucket.failed),
    statusCodes: bucket.statusCodes,
  };
}

const dbPoolTimeoutsAfter = hikariAfter['hikaricp.connections.timeout'] ?? 0;
const p95Passed = overallSummary.p95 <= SLA_MAX_P95_MS;
const p99Passed = overallSummary.p99 <= SLA_MAX_P99_MS;
const errorRatePassed = overallSummary.errorRatePct <= SLA_MAX_ERROR_RATE_PCT;
const dbPoolPassed = dbPoolTimeoutsAfter <= SLA_MAX_DB_POOL_TIMEOUTS;
const testPassed = p95Passed && p99Passed && errorRatePassed && dbPoolPassed;

console.log('--- Results Summary ---');
console.log(` Completed in:      ${overallDurationMs.toFixed(2)} ms`);
console.log(` Throughput:        ${overallSummary.throughputRps.toFixed(2)} req/s`);
console.log(` Successful:        ${overallSummary.successfulRequests} / ${overallSummary.count}`);
console.log(` Failed:            ${failedRequests} (${overallSummary.errorRatePct.toFixed(2)}%)`);
console.log(` p50 / p95 / p99:   ${overallSummary.p50.toFixed(2)} / ${overallSummary.p95.toFixed(2)} / ${overallSummary.p99.toFixed(2)} ms`);
console.log(` DB Pool Peak:      active=${peakHikariActive ?? 'n/a'}, pending=${peakHikariPending ?? 'n/a'}, timeouts=${dbPoolTimeoutsAfter}`);
console.log(` Redis Probe:       available=${redisInfo.available}, pingMs=${redisInfo.pingLatencyMs ?? 'n/a'}`);
console.log('--- Endpoint Breakdown ---');
for (const [name, m] of Object.entries(endpointSummaries)) {
  console.log(`  ${name.padEnd(28)} count=${m.count}, failed=${m.failedRequests}, p95=${m.p95.toFixed(2)}ms, statuses=${JSON.stringify(m.statusCodes)}`);
}
console.log(` Overall Result:    ${testPassed ? '✅ PASSED' : '❌ FAILED'}\n`);

mkdirSync(OUTPUT_DIR, { recursive: true });

const reportData = {
  timestamp: new Date().toISOString(),
  targetUrl: BASE_URL,
  profile: LOAD_PROFILE,
  status: testPassed ? 'PASSED' : 'FAILED',
  config: {
    concurrency: CONCURRENCY,
    totalRequests: TOTAL_REQUESTS,
    seededStudents: studentSessions.length,
    courseSlug: courseContext.courseSlug,
    lessonId: courseContext.lessonId,
    endpoints: operations.map(o => o.name),
    sla: {
      maxP95Ms: SLA_MAX_P95_MS,
      maxP99Ms: SLA_MAX_P99_MS,
      maxErrorRatePct: SLA_MAX_ERROR_RATE_PCT,
      maxDbPoolTimeouts: SLA_MAX_DB_POOL_TIMEOUTS,
    },
  },
  metrics: {
    durationMs: overallDurationMs,
    throughputRps: overallSummary.throughputRps,
    totalRequests: overallSummary.count,
    successfulRequests: overallSummary.successfulRequests,
    failedRequests,
    errorRatePct: overallSummary.errorRatePct,
    statusCodes: statusCounts,
    latenciesMs: {
      min: overallSummary.min,
      avg: overallSummary.avg,
      p50: overallSummary.p50,
      p90: overallSummary.p90,
      p95: overallSummary.p95,
      p99: overallSummary.p99,
      max: overallSummary.max,
    },
    endpoints: endpointSummaries,
    dbConnectionPool: {
      available: hikariBefore.available || hikariAfter.available,
      before: hikariBefore,
      after: hikariAfter,
      peakActive: peakHikariActive,
      peakPending: peakHikariPending,
      timeouts: dbPoolTimeoutsAfter,
    },
    redis: redisInfo,
  },
  slaCompliance: {
    p95Passed,
    p99Passed,
    errorRatePassed,
    dbPoolPassed,
    allPassed: testPassed,
  },
};

const jsonPath = resolve(OUTPUT_DIR, 'load-test-report.json');
writeFileSync(jsonPath, JSON.stringify(reportData, null, 2), 'utf-8');
console.log(`Saved JSON report to ${jsonPath}`);

const endpointRows = Object.entries(endpointSummaries)
  .map(([name, m]) => `| \`${name}\` | ${m.count} | ${m.p50.toFixed(2)} ms | ${m.p95.toFixed(2)} ms | ${m.p99.toFixed(2)} ms | ${m.throughputRps.toFixed(2)}/s | ${m.errorRatePct.toFixed(2)}% |`)
  .join('\n');

const mdSummary = `## Production Hot-Path Load Test Summary

- **Timestamp:** \`${reportData.timestamp}\`
- **Target:** \`${BASE_URL}\` (Profile: \`${LOAD_PROFILE}\`)
- **Concurrency:** \`${CONCURRENCY}\` virtual clients | **Seeded Students:** \`${studentSessions.length}\`
- **Total Requests:** \`${overallSummary.count}\` | **Throughput:** \`${overallSummary.throughputRps.toFixed(2)} req/sec\`
- **Status:** **${testPassed ? '✅ PASSED' : '❌ FAILED'}**

### Overall SLA Compliance

| Metric | Measured Value | SLA Threshold | Status |
| :--- | :--- | :--- | :--- |
| **p50 Latency** | \`${overallSummary.p50.toFixed(2)} ms\` | N/A | - |
| **p95 Latency** | \`${overallSummary.p95.toFixed(2)} ms\` | \`<= ${SLA_MAX_P95_MS} ms\` | ${p95Passed ? '✅ PASS' : '❌ FAIL'} |
| **p99 Latency** | \`${overallSummary.p99.toFixed(2)} ms\` | \`<= ${SLA_MAX_P99_MS} ms\` | ${p99Passed ? '✅ PASS' : '❌ FAIL'} |
| **Error Rate** | \`${overallSummary.errorRatePct.toFixed(2)}%\` | \`<= ${SLA_MAX_ERROR_RATE_PCT}%\` | ${errorRatePassed ? '✅ PASS' : '❌ FAIL'} |
| **DB Pool Timeouts** | \`${dbPoolTimeoutsAfter}\` | \`<= ${SLA_MAX_DB_POOL_TIMEOUTS}\` | ${dbPoolPassed ? '✅ PASS' : '❌ FAIL'} |

### Endpoint-Level Breakdown

| Endpoint | Count | p50 | p95 | p99 | Throughput | Error Rate |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
${endpointRows}

### Infrastructure Pressure
- **HikariCP Pool:** available=\`${reportData.metrics.dbConnectionPool.available}\`, peakActive=\`${peakHikariActive ?? 'n/a'}\`, peakPending=\`${peakHikariPending ?? 'n/a'}\`, timeouts=\`${dbPoolTimeoutsAfter}\`
- **Redis (${redisInfo.host}):** available=\`${redisInfo.available}\`, pingLatencyMs=\`${redisInfo.pingLatencyMs ?? 'n/a'}\`, actuatorStatus=\`${redisInfo.actuatorStatus ?? 'n/a'}\`
`;

const mdPath = resolve(OUTPUT_DIR, 'load-test-summary.md');
writeFileSync(mdPath, mdSummary, 'utf-8');
console.log(`Saved Markdown summary to ${mdPath}`);

if (!testPassed) {
  process.exit(1);
}
process.exit(0);
