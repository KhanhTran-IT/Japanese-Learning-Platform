package com.japaneselearning.module_course.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Caches only course-level published curriculum metadata (sections, lesson metadata, totals)
 * under versioned Redis keys. Never stores user-specific progress or enrollment state.
 *
 * <p>Includes a bounded local failure cooldown so Redis outages do not trigger repeated
 * network timeouts or warning stack traces on every request, while preserving automatic
 * single-probe recovery once the cooldown expires.</p>
 */
@Slf4j
@Service
public class CurriculumCacheService {

    private static final String VERSION_KEY_PREFIX = "learning:curriculum:ver:";
    private static final String PAGE_KEY_PREFIX = "learning:curriculum:page:";
    private static final Duration DEFAULT_TTL = Duration.ofSeconds(300);
    private static final int DEFAULT_FAILURE_THRESHOLD = 3;
    private static final Duration DEFAULT_FAILURE_COOLDOWN = Duration.ofSeconds(30);
    private static final int MAX_PENDING_EVICTIONS = 1000;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration cacheTtl;
    private final int failureThreshold;
    private final Duration failureCooldown;
    private final Clock clock;
    private final MeterRegistry meterRegistry;

    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicReference<Instant> cooldownUntil = new AtomicReference<>(null);
    private final AtomicBoolean probeInFlight = new AtomicBoolean(false);
    private final Set<Long> pendingEvictions = ConcurrentHashMap.newKeySet();

    @Autowired
    public CurriculumCacheService(
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            ObjectProvider<ObjectMapper> objectMapperProvider,
            ObjectProvider<MeterRegistry> meterRegistryProvider,
            @Value("${app.learning.curriculum.cache-ttl-seconds:300}") long cacheTtlSeconds,
            @Value("${app.learning.curriculum.cache-failure-threshold:3}") int failureThreshold,
            @Value("${app.learning.curriculum.cache-failure-cooldown-seconds:30}") long failureCooldownSeconds) {
        this(
                redisTemplateProvider != null ? redisTemplateProvider.getIfAvailable() : null,
                objectMapperProvider != null ? objectMapperProvider.getIfAvailable() : null,
                Duration.ofSeconds(Math.max(0L, cacheTtlSeconds)),
                failureThreshold,
                Duration.ofSeconds(Math.max(0L, failureCooldownSeconds)),
                Clock.systemUTC(),
                meterRegistryProvider != null ? meterRegistryProvider.getIfAvailable() : null
        );
    }

    public CurriculumCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper, Duration cacheTtl) {
        this(
                redisTemplate,
                objectMapper,
                cacheTtl,
                DEFAULT_FAILURE_THRESHOLD,
                DEFAULT_FAILURE_COOLDOWN,
                Clock.systemUTC(),
                null
        );
    }

    public CurriculumCacheService(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            Duration cacheTtl,
            int failureThreshold,
            Duration failureCooldown,
            Clock clock,
            MeterRegistry meterRegistry) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.cacheTtl = cacheTtl != null ? cacheTtl : DEFAULT_TTL;
        this.failureThreshold = Math.max(1, failureThreshold);
        this.failureCooldown = failureCooldown != null && !failureCooldown.isNegative()
                ? failureCooldown
                : Duration.ZERO;
        this.clock = clock != null ? clock : Clock.systemUTC();
        this.meterRegistry = meterRegistry;

        if (this.meterRegistry != null) {
            Gauge.builder("app.curriculum.cache.circuit.open", this, svc -> svc.isCircuitOpen() ? 1.0 : 0.0)
                    .description("Whether curriculum Redis cache is currently in failure cooldown (1=open, 0=closed)")
                    .register(this.meterRegistry);
        }
    }

    public CachedCurriculumPage getCachedPage(Long courseId, int page, int size) {
        if (!isCacheEnabled() || courseId == null) {
            return null;
        }
        RedisPermit permit = acquireRedisPermit("get");
        if (permit == RedisPermit.DENIED_COOLDOWN) {
            return null;
        }

        String raw;
        try {
            long version = getCurrentVersion(courseId);
            String key = buildPageKey(courseId, version, page, size);
            raw = redisTemplate.opsForValue().get(key);
            onRedisSuccess(permit);
        } catch (Exception ex) {
            onRedisFailure("get", courseId, permit, ex);
            return null;
        } finally {
            if (permit == RedisPermit.PROBE) {
                probeInFlight.set(false);
            }
        }

        if (raw == null || raw.isBlank()) {
            recordOperation("get", "miss");
            return null;
        }

        try {
            CachedCurriculumPage parsed = objectMapper.readValue(raw, CachedCurriculumPage.class);
            recordOperation("get", "hit");
            return parsed;
        } catch (JsonProcessingException ex) {
            recordFailure("get", "serialization");
            recordOperation("get", "failure");
            log.warn("Failed to deserialize curriculum page from Redis cache for course {}: {}", courseId, ex.getMessage());
            log.debug("Curriculum cache deserialization error details for course {}", courseId, ex);
            return null;
        }
    }

    public void putCachedPage(Long courseId, int page, int size, CachedCurriculumPage payload) {
        if (!isCacheEnabled() || courseId == null || payload == null) {
            return;
        }

        String serialized;
        try {
            serialized = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            recordFailure("put", "serialization");
            recordOperation("put", "failure");
            log.warn("Failed to serialize curriculum page for Redis cache (course={}): {}", courseId, ex.getMessage());
            log.debug("Curriculum cache serialization error details for course {}", courseId, ex);
            return;
        }

        RedisPermit permit = acquireRedisPermit("put");
        if (permit == RedisPermit.DENIED_COOLDOWN) {
            return;
        }

        try {
            long version = getCurrentVersion(courseId);
            String key = buildPageKey(courseId, version, page, size);
            redisTemplate.opsForValue().set(key, serialized, cacheTtl);
            onRedisSuccess(permit);
            recordOperation("put", "success");
        } catch (Exception ex) {
            onRedisFailure("put", courseId, permit, ex);
        } finally {
            if (permit == RedisPermit.PROBE) {
                probeInFlight.set(false);
            }
        }
    }

    public void evictCourseCurriculum(Long courseId) {
        if (redisTemplate == null || courseId == null) {
            return;
        }
        RedisPermit permit = acquireRedisPermit("evict");
        if (permit == RedisPermit.DENIED_COOLDOWN) {
            trackPendingEviction(courseId);
            return;
        }

        try {
            incrementCourseVersion(courseId);
            pendingEvictions.remove(courseId);
            onRedisSuccess(permit);
            recordOperation("evict", "success");
        } catch (Exception ex) {
            trackPendingEviction(courseId);
            onRedisFailure("evict", courseId, permit, ex);
        } finally {
            if (permit == RedisPermit.PROBE) {
                probeInFlight.set(false);
            }
        }
    }

    public boolean isCircuitOpen() {
        Instant until = cooldownUntil.get();
        return until != null && clock.instant().isBefore(until);
    }

    public int getConsecutiveFailures() {
        return consecutiveFailures.get();
    }

    private RedisPermit acquireRedisPermit(String operation) {
        Instant until = cooldownUntil.get();
        if (until == null) {
            return RedisPermit.NORMAL;
        }
        if (clock.instant().isBefore(until)) {
            recordCooldownSkipped(operation);
            recordOperation(operation, "skipped_cooldown");
            return RedisPermit.DENIED_COOLDOWN;
        }
        if (probeInFlight.compareAndSet(false, true)) {
            return RedisPermit.PROBE;
        }
        recordCooldownSkipped(operation);
        recordOperation(operation, "skipped_cooldown");
        return RedisPermit.DENIED_COOLDOWN;
    }

    private void onRedisSuccess(RedisPermit permit) {
        int previousFailures = consecutiveFailures.getAndSet(0);
        Instant previousCooldown = cooldownUntil.getAndSet(null);
        boolean recovered = permit == RedisPermit.PROBE || previousCooldown != null;
        if (recovered) {
            recordRecovery();
            log.info("Curriculum Redis cache recovered after {} failed operation(s); resuming normal caching", previousFailures);
            replayPendingEvictions();
        }
    }

    private void onRedisFailure(String operation, Long courseId, RedisPermit permit, Exception ex) {
        recordFailure(operation, "redis");
        recordOperation(operation, "failure");

        if (permit == RedisPermit.PROBE) {
            int failures = consecutiveFailures.incrementAndGet();
            if (!failureCooldown.isZero()) {
                Instant nextUntil = clock.instant().plus(failureCooldown);
                cooldownUntil.set(nextUntil);
                recordCooldownEntered();
                log.warn("Curriculum Redis cache probe failed on {} (course={}); extending cooldown {}s until {} ({}: {})",
                        operation, courseId, failureCooldown.toSeconds(), nextUntil,
                        ex.getClass().getSimpleName(), ex.getMessage());
            } else {
                log.warn("Curriculum Redis cache {} failed for course {} (failure {}): {}: {}",
                        operation, courseId, failures, ex.getClass().getSimpleName(), ex.getMessage());
            }
            log.debug("Curriculum Redis cache probe failure details for course {}", courseId, ex);
            return;
        }

        int failures = consecutiveFailures.incrementAndGet();
        if (failures >= failureThreshold && !failureCooldown.isZero()) {
            Instant nextUntil = clock.instant().plus(failureCooldown);
            Instant previous = cooldownUntil.getAndSet(nextUntil);
            if (previous == null) {
                recordCooldownEntered();
                log.warn("Curriculum Redis cache reached {} consecutive failures (operation={}, course={}); entering {}s cooldown until {} ({}: {})",
                        failures, operation, courseId, failureCooldown.toSeconds(), nextUntil,
                        ex.getClass().getSimpleName(), ex.getMessage());
            }
        } else {
            log.warn("Curriculum Redis cache {} failed for course {} (failure {}/{}): {}: {}",
                    operation, courseId, failures, failureThreshold,
                    ex.getClass().getSimpleName(), ex.getMessage());
        }
        log.debug("Curriculum Redis cache failure details for course {}", courseId, ex);
    }

    private void replayPendingEvictions() {
        if (pendingEvictions.isEmpty()) {
            return;
        }
        List<Long> toEvict = new ArrayList<>(pendingEvictions);
        for (Long pendingCourseId : toEvict) {
            try {
                incrementCourseVersion(pendingCourseId);
                pendingEvictions.remove(pendingCourseId);
            } catch (Exception ex) {
                log.warn("Failed to replay deferred curriculum cache eviction for course {}: {}: {}",
                        pendingCourseId, ex.getClass().getSimpleName(), ex.getMessage());
                log.debug("Deferred curriculum cache eviction error details for course {}", pendingCourseId, ex);
                break;
            }
        }
    }

    private void trackPendingEviction(Long courseId) {
        if (pendingEvictions.size() < MAX_PENDING_EVICTIONS) {
            pendingEvictions.add(courseId);
        }
    }

    private void incrementCourseVersion(Long courseId) {
        String versionKey = VERSION_KEY_PREFIX + courseId;
        // Ensure an uninitialized key starts at v1 before incrementing so the first eviction always moves to >= v2
        redisTemplate.opsForValue().setIfAbsent(versionKey, "1");
        Long nextVersion = redisTemplate.opsForValue().increment(versionKey);
        if (nextVersion != null && nextVersion < 2L) {
            redisTemplate.opsForValue().set(versionKey, "2");
        }
    }

    private long getCurrentVersion(Long courseId) {
        String versionKey = VERSION_KEY_PREFIX + courseId;
        String raw = redisTemplate.opsForValue().get(versionKey);
        if (raw == null || raw.isBlank()) {
            Boolean initialized = redisTemplate.opsForValue().setIfAbsent(versionKey, "1");
            if (Boolean.FALSE.equals(initialized)) {
                String concurrentRaw = redisTemplate.opsForValue().get(versionKey);
                Long parsedConcurrent = parsePositiveVersion(concurrentRaw);
                if (parsedConcurrent != null) {
                    return parsedConcurrent;
                }
            }
            return 1L;
        }
        Long parsed = parsePositiveVersion(raw);
        return parsed != null ? parsed : 1L;
    }

    private Long parsePositiveVersion(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            long value = Long.parseLong(raw.trim());
            return value >= 1L ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String buildPageKey(Long courseId, long version, int page, int size) {
        return PAGE_KEY_PREFIX + courseId + ":v" + version + ":p" + page + ":s" + size;
    }

    private boolean isCacheEnabled() {
        return redisTemplate != null && objectMapper != null && !cacheTtl.isZero() && !cacheTtl.isNegative();
    }

    private void recordOperation(String operation, String outcome) {
        if (meterRegistry != null) {
            Counter.builder("app.curriculum.cache.operations")
                    .description("Curriculum cache operations by type and outcome")
                    .tag("operation", operation)
                    .tag("outcome", outcome)
                    .register(meterRegistry)
                    .increment();
        }
    }

    private void recordFailure(String operation, String type) {
        if (meterRegistry != null) {
            Counter.builder("app.curriculum.cache.failures")
                    .description("Curriculum cache failures by operation and failure type")
                    .tag("operation", operation)
                    .tag("type", type)
                    .register(meterRegistry)
                    .increment();
        }
    }

    private void recordCooldownEntered() {
        if (meterRegistry != null) {
            Counter.builder("app.curriculum.cache.cooldown.entered")
                    .description("Number of times curriculum cache entered or extended failure cooldown")
                    .register(meterRegistry)
                    .increment();
        }
    }

    private void recordCooldownSkipped(String operation) {
        if (meterRegistry != null) {
            Counter.builder("app.curriculum.cache.cooldown.skipped")
                    .description("Curriculum cache operations short-circuited during failure cooldown")
                    .tag("operation", operation)
                    .register(meterRegistry)
                    .increment();
        }
    }

    private void recordRecovery() {
        if (meterRegistry != null) {
            Counter.builder("app.curriculum.cache.recoveries")
                    .description("Number of times curriculum cache recovered after Redis outage cooldown")
                    .register(meterRegistry)
                    .increment();
        }
    }

    private enum RedisPermit {
        NORMAL,
        PROBE,
        DENIED_COOLDOWN
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CachedCurriculumPage {
        private long totalElements;
        private int totalPages;
        private List<CachedLessonMetadata> lessons;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CachedLessonMetadata {
        private Long id;
        private Long sectionId;
        private String sectionTitle;
        private Integer sectionSortOrder;
        private String title;
        private Integer sortOrder;
        private Integer durationMinutes;
        private Boolean isPreview;
    }
}
