package com.japaneselearning.module_admin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.japaneselearning.module_admin.dto.AdminDashboardRes;
import com.japaneselearning.module_admin.dto.RecentCourseRes;
import com.japaneselearning.module_admin.dto.RecentUserRes;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_user.enums.RoleName;
import com.japaneselearning.module_user.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class AdminDashboardServiceImpl implements AdminDashboardService {

    static final String DASHBOARD_CACHE_KEY = "admin:dashboard:stats:v1";
    private static final Pageable TOP_FIVE_PAGEABLE = PageRequest.of(0, 5);
    private static final Duration DEFAULT_CACHE_TTL = Duration.ofSeconds(30);

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration cacheTtl;

    @Autowired
    public AdminDashboardServiceImpl(
            UserRepository userRepository,
            CourseRepository courseRepository,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            ObjectProvider<ObjectMapper> objectMapperProvider,
            @Value("${app.admin.dashboard.cache-ttl-seconds:30}") long cacheTtlSeconds) {
        this(
                userRepository,
                courseRepository,
                redisTemplateProvider != null ? redisTemplateProvider.getIfAvailable() : null,
                objectMapperProvider != null ? objectMapperProvider.getIfAvailable() : null,
                Duration.ofSeconds(Math.max(0L, cacheTtlSeconds))
        );
    }

    AdminDashboardServiceImpl(
            UserRepository userRepository,
            CourseRepository courseRepository,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            Duration cacheTtl) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.cacheTtl = cacheTtl != null ? cacheTtl : DEFAULT_CACHE_TTL;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardRes getDashboardStats() {
        AdminDashboardRes cached = readFromCache();
        if (cached != null) {
            return cached;
        }

        UserRepository.AdminDashboardCountsProjection counts = userRepository.findDashboardCounts();

        List<UserRepository.RecentUserSummaryProjection> recentUserRows =
                userRepository.findRecentUserSummaries(TOP_FIVE_PAGEABLE);
        Map<Long, Set<RoleName>> rolesByUserId = loadRolesForUsers(recentUserRows);

        List<RecentUserRes> recentUsers = recentUserRows.stream()
                .map(user -> RecentUserRes.builder()
                        .id(user.getId())
                        .fullName(user.getFullName())
                        .email(user.getEmail())
                        .role(determinePrimaryRole(rolesByUserId.get(user.getId())))
                        .createdAt(user.getCreatedAt())
                        .build())
                .toList();

        List<RecentCourseRes> recentCourses = courseRepository.findRecentCourseSummaries(TOP_FIVE_PAGEABLE)
                .stream()
                .map(course -> RecentCourseRes.builder()
                        .id(course.getId())
                        .title(course.getTitle())
                        .teacherName(course.getTeacherName())
                        .isPublished(course.getStatus() == CourseStatus.PUBLISHED)
                        .createdAt(course.getCreatedAt())
                        .build())
                .toList();

        AdminDashboardRes stats = AdminDashboardRes.builder()
                .totalUsers(counts != null ? counts.getTotalUsers() : 0L)
                .totalCourses(counts != null ? counts.getTotalCourses() : 0L)
                .totalLessons(counts != null ? counts.getTotalLessons() : 0L)
                .totalEnrollments(counts != null ? counts.getTotalEnrollments() : 0L)
                .recentUsers(recentUsers)
                .recentCourses(recentCourses)
                .build();

        writeToCache(stats);
        return stats;
    }

    private Map<Long, Set<RoleName>> loadRolesForUsers(List<UserRepository.RecentUserSummaryProjection> users) {
        if (users == null || users.isEmpty()) {
            return Collections.emptyMap();
        }

        List<Long> userIds = users.stream()
                .map(UserRepository.RecentUserSummaryProjection::getId)
                .toList();

        List<UserRepository.UserRoleProjection> roleRows = userRepository.findRoleNamesByUserIds(userIds);
        if (roleRows == null || roleRows.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Long, Set<RoleName>> rolesByUserId = new HashMap<>();
        for (UserRepository.UserRoleProjection row : roleRows) {
            if (row.getUserId() != null && row.getRoleName() != null) {
                rolesByUserId
                        .computeIfAbsent(row.getUserId(), ignored -> EnumSet.noneOf(RoleName.class))
                        .add(row.getRoleName());
            }
        }
        return rolesByUserId;
    }

    private AdminDashboardRes readFromCache() {
        if (!isCacheEnabled()) {
            return null;
        }
        try {
            String raw = redisTemplate.opsForValue().get(DASHBOARD_CACHE_KEY);
            if (raw == null || raw.isBlank()) {
                return null;
            }
            return objectMapper.readValue(raw, AdminDashboardRes.class);
        } catch (Exception ex) {
            log.warn("Failed to read admin dashboard stats from Redis cache, falling back to database", ex);
            return null;
        }
    }

    private void writeToCache(AdminDashboardRes stats) {
        if (!isCacheEnabled() || stats == null) {
            return;
        }
        try {
            String payload = objectMapper.writeValueAsString(stats);
            redisTemplate.opsForValue().set(DASHBOARD_CACHE_KEY, payload, cacheTtl);
        } catch (Exception ex) {
            log.warn("Failed to write admin dashboard stats to Redis cache", ex);
        }
    }

    private boolean isCacheEnabled() {
        return redisTemplate != null && objectMapper != null && !cacheTtl.isZero() && !cacheTtl.isNegative();
    }

    private String determinePrimaryRole(Set<RoleName> roleNames) {
        if (roleNames == null || roleNames.isEmpty()) {
            return RoleName.GUEST.name();
        }
        if (roleNames.contains(RoleName.SUPER_ADMIN)) {
            return RoleName.SUPER_ADMIN.name();
        }
        if (roleNames.contains(RoleName.ADMIN)) {
            return RoleName.ADMIN.name();
        }
        if (roleNames.contains(RoleName.TEACHER)) {
            return RoleName.TEACHER.name();
        }
        if (roleNames.contains(RoleName.CONTENT_EDITOR)) {
            return RoleName.CONTENT_EDITOR.name();
        }
        if (roleNames.contains(RoleName.STUDENT)) {
            return RoleName.STUDENT.name();
        }
        return roleNames.iterator().next().name();
    }
}
