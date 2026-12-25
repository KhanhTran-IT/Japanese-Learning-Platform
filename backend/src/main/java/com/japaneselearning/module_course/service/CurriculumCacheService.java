package com.japaneselearning.module_course.service;

import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.time.Duration;
import java.util.List;

/**
 * Caches only course-level published curriculum metadata (sections, lesson metadata, totals)
 * under versioned Redis keys. Never stores user-specific progress or enrollment state.
 */
@Slf4j
@Service
public class CurriculumCacheService {

    private static final String VERSION_KEY_PREFIX = "learning:curriculum:ver:";
    private static final String PAGE_KEY_PREFIX = "learning:curriculum:page:";
    private static final Duration DEFAULT_TTL = Duration.ofSeconds(300);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration cacheTtl;

    @Autowired
    public CurriculumCacheService(
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            ObjectProvider<ObjectMapper> objectMapperProvider,
            @Value("${app.learning.curriculum.cache-ttl-seconds:300}") long cacheTtlSeconds) {
        this(
                redisTemplateProvider != null ? redisTemplateProvider.getIfAvailable() : null,
                objectMapperProvider != null ? objectMapperProvider.getIfAvailable() : null,
                Duration.ofSeconds(Math.max(0L, cacheTtlSeconds))
        );
    }

    public CurriculumCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper, Duration cacheTtl) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.cacheTtl = cacheTtl != null ? cacheTtl : DEFAULT_TTL;
    }

    public CachedCurriculumPage getCachedPage(Long courseId, int page, int size) {
        if (!isCacheEnabled() || courseId == null) {
            return null;
        }
        try {
            long version = getCurrentVersion(courseId);
            String key = buildPageKey(courseId, version, page, size);
            String raw = redisTemplate.opsForValue().get(key);
            if (raw == null || raw.isBlank()) {
                return null;
            }
            return objectMapper.readValue(raw, CachedCurriculumPage.class);
        } catch (Exception ex) {
            log.warn("Failed to read curriculum page from Redis cache for course {}, falling back to DB", courseId, ex);
            return null;
        }
    }

    public void putCachedPage(Long courseId, int page, int size, CachedCurriculumPage payload) {
        if (!isCacheEnabled() || courseId == null || payload == null) {
            return;
        }
        try {
            long version = getCurrentVersion(courseId);
            String key = buildPageKey(courseId, version, page, size);
            String serialized = objectMapper.writeValueAsString(payload);
            redisTemplate.opsForValue().set(key, serialized, cacheTtl);
        } catch (Exception ex) {
            log.warn("Failed to write curriculum page to Redis cache for course {}", courseId, ex);
        }
    }

    public void evictCourseCurriculum(Long courseId) {
        if (redisTemplate == null || courseId == null) {
            return;
        }
        try {
            redisTemplate.opsForValue().increment(VERSION_KEY_PREFIX + courseId);
        } catch (Exception ex) {
            log.warn("Failed to increment curriculum cache version for course {}", courseId, ex);
        }
    }

    private long getCurrentVersion(Long courseId) {
        String raw = redisTemplate.opsForValue().get(VERSION_KEY_PREFIX + courseId);
        if (raw == null || raw.isBlank()) {
            return 1L;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            return 1L;
        }
    }

    private String buildPageKey(Long courseId, long version, int page, int size) {
        return PAGE_KEY_PREFIX + courseId + ":v" + version + ":p" + page + ":s" + size;
    }

    private boolean isCacheEnabled() {
        return redisTemplate != null && objectMapper != null && !cacheTtl.isZero() && !cacheTtl.isNegative();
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
