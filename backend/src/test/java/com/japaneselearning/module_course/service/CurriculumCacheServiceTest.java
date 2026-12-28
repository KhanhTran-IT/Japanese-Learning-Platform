package com.japaneselearning.module_course.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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

        CurriculumCacheService.CachedCurriculumPage payload = samplePage(55L, "Lesson 1");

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
    @DisplayName("First eviction after cache population never reuses v1 and repeated evictions increment monotonically")
    void firstEvictionAndRepeatedEvictions_incrementMonotonicallyWithoutReusingV1() {
        Map<String, String> redisStore = new HashMap<>();
        stubInMemoryRedis(redisStore);

        // 1. Initial cache miss + population initializes version key to v1
        assertThat(cacheService.getCachedPage(42L, 0, 50)).isNull();
        assertThat(redisStore).containsEntry("learning:curriculum:ver:42", "1");

        CurriculumCacheService.CachedCurriculumPage v1Payload = samplePage(1L, "Old Title");
        cacheService.putCachedPage(42L, 0, 50, v1Payload);
        assertThat(redisStore).containsKey("learning:curriculum:page:42:v1:p0:s50");
        assertThat(cacheService.getCachedPage(42L, 0, 50).getLessons().get(0).getTitle()).isEqualTo("Old Title");

        // 2. First eviction MUST advance version to v2 (never reuse v1), invalidating cached v1 entry
        cacheService.evictCourseCurriculum(42L);
        assertThat(redisStore).containsEntry("learning:curriculum:ver:42", "2");
        assertThat(cacheService.getCachedPage(42L, 0, 50)).isNull();

        // 3. Re-populate under v2
        CurriculumCacheService.CachedCurriculumPage v2Payload = samplePage(1L, "Updated Title");
        cacheService.putCachedPage(42L, 0, 50, v2Payload);
        assertThat(redisStore).containsKey("learning:curriculum:page:42:v2:p0:s50");
        assertThat(cacheService.getCachedPage(42L, 0, 50).getLessons().get(0).getTitle()).isEqualTo("Updated Title");

        // 4. Repeated evictions advance monotonically to v3, v4
        cacheService.evictCourseCurriculum(42L);
        assertThat(redisStore).containsEntry("learning:curriculum:ver:42", "3");
        assertThat(cacheService.getCachedPage(42L, 0, 50)).isNull();

        cacheService.evictCourseCurriculum(42L);
        assertThat(redisStore).containsEntry("learning:curriculum:ver:42", "4");
    }

    @Test
    @DisplayName("First eviction when version key was never initialized still advances to v2")
    void evictCourseCurriculum_whenVersionMissing_initializesTo1ThenIncrementsTo2() {
        when(valueOperations.setIfAbsent("learning:curriculum:ver:42", "1")).thenReturn(true);
        when(valueOperations.increment("learning:curriculum:ver:42")).thenReturn(2L);

        cacheService.evictCourseCurriculum(42L);

        InOrder inOrder = inOrder(valueOperations);
        inOrder.verify(valueOperations).setIfAbsent("learning:curriculum:ver:42", "1");
        inOrder.verify(valueOperations).increment("learning:curriculum:ver:42");
    }

    @Test
    @DisplayName("Handles missing, blank, non-numeric, and non-positive version values safely")
    void malformedOrMissingVersionValues_fallBackSafelyAndRepairOnEviction() {
        // Missing / blank / malformed version reads fall back to v1
        when(valueOperations.get("learning:curriculum:ver:10")).thenReturn(null);
        when(valueOperations.setIfAbsent("learning:curriculum:ver:10", "1")).thenReturn(true);
        cacheService.putCachedPage(10L, 0, 50, samplePage(1L, "Missing"));
        verify(valueOperations).set(eq("learning:curriculum:page:10:v1:p0:s50"), anyString(), eq(Duration.ofMinutes(5)));

        when(valueOperations.get("learning:curriculum:ver:11")).thenReturn("not-a-number");
        cacheService.putCachedPage(11L, 0, 50, samplePage(2L, "Malformed"));
        verify(valueOperations).set(eq("learning:curriculum:page:11:v1:p0:s50"), anyString(), eq(Duration.ofMinutes(5)));

        when(valueOperations.get("learning:curriculum:ver:12")).thenReturn("0");
        cacheService.putCachedPage(12L, 0, 50, samplePage(3L, "Zero"));
        verify(valueOperations).set(eq("learning:curriculum:page:12:v1:p0:s50"), anyString(), eq(Duration.ofMinutes(5)));

        // If increment returns < 2 (e.g. negative/zero corrupted counter), eviction repairs it to 2
        when(valueOperations.setIfAbsent("learning:curriculum:ver:12", "1")).thenReturn(false);
        when(valueOperations.increment("learning:curriculum:ver:12")).thenReturn(0L);
        cacheService.evictCourseCurriculum(12L);
        verify(valueOperations).set("learning:curriculum:ver:12", "2");
    }

    @Test
    @DisplayName("Degrades gracefully when Redis throws connection failure")
    void redisFailure_degradesGracefully() {
        when(valueOperations.get(anyString())).thenThrow(new RedisConnectionFailureException("Redis down"));
        doThrow(new RedisConnectionFailureException("Redis down"))
                .when(valueOperations).setIfAbsent(anyString(), anyString());

        assertThat(cacheService.getCachedPage(10L, 0, 50)).isNull();
        cacheService.putCachedPage(10L, 0, 50, samplePage(1L, "Fallback"));
        cacheService.evictCourseCurriculum(10L);
    }

    private void stubInMemoryRedis(Map<String, String> store) {
        when(valueOperations.get(anyString())).thenAnswer(inv -> store.get(inv.getArgument(0)));
        when(valueOperations.setIfAbsent(anyString(), anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            String val = inv.getArgument(1);
            if (store.containsKey(key)) {
                return false;
            }
            store.put(key, val);
            return true;
        });
        when(valueOperations.increment(anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            long current = Long.parseLong(store.getOrDefault(key, "0"));
            long next = current + 1L;
            store.put(key, String.valueOf(next));
            return next;
        });
        lenient().doAnswer(inv -> {
            store.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(valueOperations).set(anyString(), anyString());
        doAnswer(inv -> {
            store.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(valueOperations).set(anyString(), anyString(), any(Duration.class));
    }

    private CurriculumCacheService.CachedCurriculumPage samplePage(Long lessonId, String title) {
        return CurriculumCacheService.CachedCurriculumPage.builder()
                .totalElements(120)
                .totalPages(3)
                .lessons(List.of(CurriculumCacheService.CachedLessonMetadata.builder()
                        .id(lessonId)
                        .sectionId(7L)
                        .sectionTitle("Section 1")
                        .sectionSortOrder(1)
                        .title(title)
                        .sortOrder(1)
                        .durationMinutes(10)
                        .isPreview(true)
                        .build()))
                .build();
    }
}
