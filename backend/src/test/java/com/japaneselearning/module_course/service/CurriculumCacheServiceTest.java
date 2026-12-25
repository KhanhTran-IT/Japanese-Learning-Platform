package com.japaneselearning.module_course.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CurriculumCacheServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ObjectMapper objectMapper;
    private CurriculumCacheService cacheService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        cacheService = new CurriculumCacheService(redisTemplate, objectMapper, Duration.ofMinutes(5));
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    @DisplayName("Caches and retrieves course-level curriculum page under versioned key with explicit TTL")
    void putAndGetCachedPage_usesVersionedKeyAndTtl() throws Exception {
        when(valueOperations.get("learning:curriculum:ver:10")).thenReturn("2");

        CurriculumCacheService.CachedCurriculumPage payload = CurriculumCacheService.CachedCurriculumPage.builder()
                .totalElements(120)
                .totalPages(3)
                .lessons(List.of(CurriculumCacheService.CachedLessonMetadata.builder()
                        .id(55L)
                        .sectionId(7L)
                        .sectionTitle("Section 1")
                        .sectionSortOrder(1)
                        .title("Lesson 1")
                        .sortOrder(1)
                        .durationMinutes(10)
                        .isPreview(true)
                        .build()))
                .build();

        cacheService.putCachedPage(10L, 1, 50, payload);
        String expectedKey = "learning:curriculum:page:10:v2:p1:s50";
        verify(valueOperations).set(eq(expectedKey), anyString(), eq(Duration.ofMinutes(5)));

        String serialized = objectMapper.writeValueAsString(payload);
        when(valueOperations.get(expectedKey)).thenReturn(serialized);

        CurriculumCacheService.CachedCurriculumPage hit = cacheService.getCachedPage(10L, 1, 50);
        assertThat(hit).isNotNull();
        assertThat(hit.getTotalElements()).isEqualTo(120);
        assertThat(hit.getTotalPages()).isEqualTo(3);
        assertThat(hit.getLessons()).hasSize(1);
        assertThat(hit.getLessons().get(0).getId()).isEqualTo(55L);
    }

    @Test
    @DisplayName("evictCourseCurriculum increments course version key")
    void evictCourseCurriculum_incrementsVersionKey() {
        cacheService.evictCourseCurriculum(42L);
        verify(valueOperations).increment("learning:curriculum:ver:42");
    }

    @Test
    @DisplayName("Degrades gracefully when Redis throws connection failure")
    void redisFailure_degradesGracefully() {
        when(valueOperations.get(anyString())).thenThrow(new RedisConnectionFailureException("Redis down"));

        assertThat(cacheService.getCachedPage(10L, 0, 50)).isNull();
        cacheService.evictCourseCurriculum(10L);
    }
}
