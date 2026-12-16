import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import { execFile } from 'node:child_process';
import { promisify } from 'node:util';
import { mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';

const execFileAsync = promisify(execFile);
const SCRIPT_PATH = resolve('scripts/ci/load_test.mjs');

function startMockBackend() {
  let tokenSeq = 0;
  const server = http.createServer(async (req, res) => {
    const url = new URL(req.url, 'http://127.0.0.1');
    const path = url.pathname;

    const sendJson = (status, body, extraHeaders = {}) => {
      res.writeHead(status, { 'Content-Type': 'application/json', ...extraHeaders });
      res.end(JSON.stringify(body));
    };

    if (path === '/actuator/health' || path === '/api/health') {
      return sendJson(200, { status: 'UP', components: { redis: { status: 'UP' } } });
    }
    if (path.startsWith('/actuator/metrics/hikaricp.connections.')) {
      const val = path.endsWith('timeout') ? 0 : path.endsWith('max') ? 15 : 2;
      return sendJson(200, { measurements: [{ value: val }] });
    }
    if (path === '/api/v1/courses') {
      return sendJson(200, {
        code: 1000,
        result: { content: [{ id: 10, slug: 'mock-n5-course' }] },
      });
    }
    if (path === '/api/v1/courses/mock-n5-course/curriculum') {
      return sendJson(200, {
        code: 1000,
        result: { content: [{ id: 101, sectionId: 1, title: 'Lesson 1', isPreview: true }] },
      });
    }
    if (path === '/api/auth/register') {
      let bodyStr = '';
      for await (const chunk of req) bodyStr += chunk;
      const parsed = JSON.parse(bodyStr || '{}');
      if (!parsed.confirmPassword || parsed.confirmPassword !== parsed.password) {
        return sendJson(400, { code: 400, message: 'confirmPassword is required' });
      }
      return sendJson(200, { code: 1000, result: { id: ++tokenSeq } });
    }
    if (path === '/api/auth/login') {
      const nextRefresh = `refresh-${++tokenSeq}`;
      return sendJson(
        200,
        { code: 1000, result: { accessToken: `access-${tokenSeq}` } },
        { 'Set-Cookie': `refresh_token=${nextRefresh}; Path=/; HttpOnly` }
      );
    }
    if (path === '/api/auth/refresh-token') {
      const cookieHeader = req.headers.cookie || '';
      if (!cookieHeader.includes('refresh_token=')) {
        return sendJson(401, { code: 401, message: 'Missing refresh_token cookie' });
      }
      const nextRefresh = `refresh-${++tokenSeq}`;
      return sendJson(
        200,
        { code: 1000, result: { accessToken: `access-${tokenSeq}` } },
        { 'Set-Cookie': `refresh_token=${nextRefresh}; Path=/; HttpOnly` }
      );
    }
    if (path === '/api/v1/courses/10/enroll') {
      return sendJson(200, { code: 1000, result: null });
    }
    if (path === '/api/users/me/progress') {
      return sendJson(200, { code: 1000, result: { totalXp: 0 } });
    }
    if (path === '/api/users/me/courses/paged') {
      return sendJson(200, { code: 1000, result: { content: [] } });
    }
    if (path === '/api/v1/lessons/101/progress') {
      return sendJson(200, { code: 1000, result: null });
    }
    if (path === '/api/v1/lessons/101/quizzes') {
      return sendJson(200, { code: 1000, result: [] });
    }
    if (path === '/api/v1/users/me/quiz-attempts') {
      return sendJson(200, { code: 1000, result: { content: [] } });
    }
    return sendJson(404, { code: 404, message: 'Not found' });
  });

  return new Promise((resolveServer) => {
    server.listen(0, '127.0.0.1', () => {
      const addr = server.address();
      resolveServer({ server, baseUrl: `http://127.0.0.1:${addr.port}` });
    });
  });
}

test('load_test.mjs executes all public and authenticated hot paths and writes reports', async () => {
  const { server, baseUrl } = await startMockBackend();
  const outDir = mkdtempSync(join(tmpdir(), 'load-test-'));

  try {
    await execFileAsync('node', [SCRIPT_PATH], {
      env: {
        ...process.env,
        TARGET_URL: baseUrl,
        LOAD_PROFILE: 'mixed',
        LOAD_CONCURRENCY: '4',
        LOAD_TOTAL_REQUESTS: '44',
        PERF_STUDENT_COUNT: '4',
        OUTPUT_DIR: outDir,
        SLA_MAX_P95_MS: '1000',
        SLA_MAX_P99_MS: '2000',
        SLA_MAX_ERROR_RATE_PCT: '0',
        SLA_MAX_DB_POOL_TIMEOUTS: '0',
      },
    });

    const report = JSON.parse(readFileSync(join(outDir, 'load-test-report.json'), 'utf8'));
    const summary = readFileSync(join(outDir, 'load-test-summary.md'), 'utf8');

    assert.equal(report.status, 'PASSED');
    assert.equal(report.metrics.totalRequests, 44);
    assert.equal(report.metrics.failedRequests, 0);
    assert.equal(report.metrics.dbConnectionPool.available, true);
    assert.equal(report.metrics.dbConnectionPool.timeouts, 0);

    const expectedEndpoints = [
      'public.actuator_health',
      'public.api_health',
      'public.courses_list',
      'public.course_curriculum',
      'auth.login',
      'auth.refresh_token',
      'student.dashboard_progress',
      'student.my_courses',
      'student.lesson_progress',
      'student.quiz_discovery',
      'student.quiz_history',
    ];
    for (const ep of expectedEndpoints) {
      assert.ok(report.metrics.endpoints[ep], `Missing endpoint metrics for ${ep}`);
      assert.equal(report.metrics.endpoints[ep].failedRequests, 0);
      assert.ok(summary.includes(ep), `Summary markdown missing ${ep}`);
    }
  } finally {
    server.close();
    rmSync(outDir, { recursive: true, force: true });
  }
});

test('load_test.mjs refuses mutating/seeding run against non-local production URLs', async () => {
  await assert.rejects(
    execFileAsync('node', [SCRIPT_PATH], {
      env: {
        ...process.env,
        TARGET_URL: 'https://api.example-prod.com',
        LOAD_PROFILE: 'mixed',
      },
    }),
    (err) => err.code === 1 && err.stderr.includes('REFUSING to run mutating/seeding load test')
  );
});
