package com.japaneselearning.module_admin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.japaneselearning.module_admin.dto.AdminDashboardRes;
import com.japaneselearning.module_admin.dto.RecentCourseRes;
import com.japaneselearning.module_admin.dto.RecentUserRes;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_user.enums.RoleName;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ObjectMapper objectMapper;
    private AdminDashboardServiceImpl adminDashboardService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        adminDashboardService = new AdminDashboardServiceImpl(
                userRepository,
                courseRepository,
                null,
                objectMapper,
                Duration.ofSeconds(30)
        );
    }

    @Test
    @DisplayName("getDashboardStats should have @Transactional(readOnly = true)")
    void getDashboardStats_shouldHaveTransactionalReadOnlyAnnotation() throws NoSuchMethodException {
        Method method = AdminDashboardServiceImpl.class.getMethod("getDashboardStats");
        Transactional annotation = method.getAnnotation(Transactional.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.readOnly()).isTrue();
    }

    @Test
    @DisplayName("getDashboardStats should aggregate counts, resolve primary roles, and map recent items accurately")
    void getDashboardStats_shouldAggregateSuccessfully() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 22, 8, 30, 0);

        UserRepository.AdminDashboardCountsProjection counts = mockCounts(150L, 12L, 85L, 340L);
        when(userRepository.findDashboardCounts()).thenReturn(counts);

        UserRepository.RecentUserSummaryProjection user1 = mockUserSummary(1L, "Tanaka Taro", "tanaka@example.com", now);
        UserRepository.RecentUserSummaryProjection user2 = mockUserSummary(2L, "No Role User", "guest@example.com", now.minusMinutes(5));
        when(userRepository.findRecentUserSummaries(PageRequest.of(0, 5))).thenReturn(List.of(user1, user2));

        UserRepository.UserRoleProjection roleStudent = mockUserRole(1L, RoleName.STUDENT);
        UserRepository.UserRoleProjection roleAdmin = mockUserRole(1L, RoleName.ADMIN);
        when(userRepository.findRoleNamesByUserIds(List.of(1L, 2L))).thenReturn(List.of(roleStudent, roleAdmin));

        CourseRepository.RecentCourseSummaryProjection course = mockCourseSummary(
                10L, "JLPT N3 Mastery", "Sensei Honda", CourseStatus.PUBLISHED, now);
        when(courseRepository.findRecentCourseSummaries(PageRequest.of(0, 5))).thenReturn(List.of(course));

        AdminDashboardRes result = adminDashboardService.getDashboardStats();

        assertThat(result.getTotalUsers()).isEqualTo(150L);
        assertThat(result.getTotalCourses()).isEqualTo(12L);
        assertThat(result.getTotalLessons()).isEqualTo(85L);
        assertThat(result.getTotalEnrollments()).isEqualTo(340L);

        assertThat(result.getRecentUsers()).hasSize(2);
        assertThat(result.getRecentUsers().get(0).getFullName()).isEqualTo("Tanaka Taro");
        assertThat(result.getRecentUsers().get(0).getRole()).isEqualTo("ADMIN");
        assertThat(result.getRecentUsers().get(1).getRole()).isEqualTo("GUEST");

        assertThat(result.getRecentCourses()).hasSize(1);
        assertThat(result.getRecentCourses().get(0).getTitle()).isEqualTo("JLPT N3 Mastery");
        assertThat(result.getRecentCourses().get(0).getTeacherName()).isEqualTo("Sensei Honda");
        assertThat(result.getRecentCourses().get(0).getIsPublished()).isTrue();
    }

    @Test
    @DisplayName("getDashboardStats skips role batch query when there are no users")
    void getDashboardStats_emptyDatabase_skipsRoleLookup() {
        var counts = mockCounts(0L, 0L, 0L, 0L);
        when(userRepository.findDashboardCounts()).thenReturn(counts);
        when(userRepository.findRecentUserSummaries(PageRequest.of(0, 5))).thenReturn(List.of());
        when(courseRepository.findRecentCourseSummaries(PageRequest.of(0, 5))).thenReturn(List.of());

        AdminDashboardRes result = adminDashboardService.getDashboardStats();

        assertThat(result.getTotalUsers()).isZero();
        assertThat(result.getRecentUsers()).isEmpty();
        assertThat(result.getRecentCourses()).isEmpty();
        verify(userRepository, never()).findRoleNamesByUserIds(any());
    }

    @Test
    @DisplayName("getDashboardStats writes to Redis cache on miss with explicit TTL and serves from cache on hit")
    void getDashboardStats_usesRedisCacheWithExplicitTtl() throws Exception {
        Duration ttl = Duration.ofSeconds(30);
        AdminDashboardServiceImpl cachedService = new AdminDashboardServiceImpl(
                userRepository, courseRepository, redisTemplate, objectMapper, ttl);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(AdminDashboardServiceImpl.DASHBOARD_CACHE_KEY)).thenReturn(null);

        LocalDateTime now = LocalDateTime.of(2026, 12, 22, 8, 30, 0);
        var counts = mockCounts(20L, 5L, 40L, 100L);
        var cachedUser = mockUserSummary(9L, "Cached User", "cached@example.com", now);
        var cachedRole = mockUserRole(9L, RoleName.STUDENT);
        var cachedCourse = mockCourseSummary(3L, "Cached Course", "Teacher", CourseStatus.DRAFT, now);

        when(userRepository.findDashboardCounts()).thenReturn(counts);
        when(userRepository.findRecentUserSummaries(PageRequest.of(0, 5)))
                .thenReturn(List.of(cachedUser));
        when(userRepository.findRoleNamesByUserIds(List.of(9L)))
                .thenReturn(List.of(cachedRole));
        when(courseRepository.findRecentCourseSummaries(PageRequest.of(0, 5)))
                .thenReturn(List.of(cachedCourse));

        AdminDashboardRes missResult = cachedService.getDashboardStats();
        assertThat(missResult.getTotalUsers()).isEqualTo(20L);

        verify(valueOperations).set(eq(AdminDashboardServiceImpl.DASHBOARD_CACHE_KEY), any(String.class), eq(ttl));

        // Now simulate cache hit
        reset(userRepository, courseRepository);
        String cachedJson = objectMapper.writeValueAsString(AdminDashboardRes.builder()
                .totalUsers(20L)
                .totalCourses(5L)
                .totalLessons(40L)
                .totalEnrollments(100L)
                .recentUsers(List.of(RecentUserRes.builder().id(9L).fullName("Cached User").role("STUDENT").createdAt(now).build()))
                .recentCourses(List.of(RecentCourseRes.builder().id(3L).title("Cached Course").isPublished(false).createdAt(now).build()))
                .build());
        when(valueOperations.get(AdminDashboardServiceImpl.DASHBOARD_CACHE_KEY)).thenReturn(cachedJson);

        AdminDashboardRes hitResult = cachedService.getDashboardStats();
        assertThat(hitResult.getTotalUsers()).isEqualTo(20L);
        assertThat(hitResult.getRecentUsers()).hasSize(1);
        assertThat(hitResult.getRecentUsers().get(0).getEmail()).isNull();
        verifyNoInteractions(userRepository, courseRepository);
    }

    @Test
    @DisplayName("getDashboardStats falls back to database gracefully when Redis fails")
    void getDashboardStats_redisFailure_degradesGracefully() {
        AdminDashboardServiceImpl cachedService = new AdminDashboardServiceImpl(
                userRepository, courseRepository, redisTemplate, objectMapper, Duration.ofSeconds(30));

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(AdminDashboardServiceImpl.DASHBOARD_CACHE_KEY))
                .thenThrow(new RedisConnectionFailureException("Redis down"));
        doThrow(new RedisConnectionFailureException("Redis down"))
                .when(valueOperations).set(eq(AdminDashboardServiceImpl.DASHBOARD_CACHE_KEY), any(String.class), any(Duration.class));

        var counts = mockCounts(5L, 2L, 10L, 15L);
        when(userRepository.findDashboardCounts()).thenReturn(counts);
        when(userRepository.findRecentUserSummaries(PageRequest.of(0, 5))).thenReturn(List.of());
        when(courseRepository.findRecentCourseSummaries(PageRequest.of(0, 5))).thenReturn(List.of());

        AdminDashboardRes result = cachedService.getDashboardStats();
        assertThat(result.getTotalUsers()).isEqualTo(5L);
        assertThat(result.getTotalCourses()).isEqualTo(2L);
    }

    private UserRepository.AdminDashboardCountsProjection mockCounts(long users, long courses, long lessons, long enrollments) {
        UserRepository.AdminDashboardCountsProjection counts = mock(UserRepository.AdminDashboardCountsProjection.class);
        when(counts.getTotalUsers()).thenReturn(users);
        when(counts.getTotalCourses()).thenReturn(courses);
        when(counts.getTotalLessons()).thenReturn(lessons);
        when(counts.getTotalEnrollments()).thenReturn(enrollments);
        return counts;
    }

    private UserRepository.RecentUserSummaryProjection mockUserSummary(Long id, String fullName, String email, LocalDateTime createdAt) {
        UserRepository.RecentUserSummaryProjection p = mock(UserRepository.RecentUserSummaryProjection.class);
        when(p.getId()).thenReturn(id);
        when(p.getFullName()).thenReturn(fullName);
        when(p.getEmail()).thenReturn(email);
        when(p.getCreatedAt()).thenReturn(createdAt);
        return p;
    }

    private UserRepository.UserRoleProjection mockUserRole(Long userId, RoleName roleName) {
        UserRepository.UserRoleProjection p = mock(UserRepository.UserRoleProjection.class);
        when(p.getUserId()).thenReturn(userId);
        when(p.getRoleName()).thenReturn(roleName);
        return p;
    }

    private CourseRepository.RecentCourseSummaryProjection mockCourseSummary(
            Long id, String title, String teacherName, CourseStatus status, LocalDateTime createdAt) {
        CourseRepository.RecentCourseSummaryProjection p = mock(CourseRepository.RecentCourseSummaryProjection.class);
        when(p.getId()).thenReturn(id);
        when(p.getTitle()).thenReturn(title);
        when(p.getTeacherName()).thenReturn(teacherName);
        when(p.getStatus()).thenReturn(status);
        when(p.getCreatedAt()).thenReturn(createdAt);
        return p;
    }
}
