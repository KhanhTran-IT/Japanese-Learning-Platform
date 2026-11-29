package com.japaneselearning.module_user.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.common.response.PageResponse;
import com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_learning.dto.MyCourseRes;
import com.japaneselearning.module_learning.dto.MyProgressOverviewRes;
import com.japaneselearning.module_learning.repository.LessonProgressRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentDashboardServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private LessonProgressRepository progressRepository;

    @InjectMocks
    private StudentDashboardServiceImpl studentDashboardService;

    private User student;

    @BeforeEach
    void setUp() {
        student = User.builder().id(42L).email("student@example.com").build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("student@example.com", "password"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private CourseEnrollmentRepository.EnrolledCourseProjection mockProjection(
            Long courseId, String title, String slug, Integer totalLessons, LocalDateTime enrolledAt) {
        CourseEnrollmentRepository.EnrolledCourseProjection p =
                mock(CourseEnrollmentRepository.EnrolledCourseProjection.class);
        when(p.getCourseId()).thenReturn(courseId);
        when(p.getCourseName()).thenReturn(title);
        when(p.getSlug()).thenReturn(slug);
        when(p.getThumbnailUrl()).thenReturn("https://cdn.example.com/" + slug + ".png");
        when(p.getTotalLessons()).thenReturn(totalLessons);
        when(p.getEnrolledAt()).thenReturn(enrolledAt);
        return p;
    }

    @Test
    @DisplayName("getMyCourses() delegates to bounded Pageable (0, 50) without loading full entities")
    void getMyCourses_usesBoundedPageableAndSqlProjections() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        var p1 = mockProjection(10L, "N5", "n5", 10, LocalDateTime.of(2026, 11, 20, 9, 0));
        when(enrollmentRepository.findAccessibleEnrolledCourses(
                42L,
                EnrollmentAccessPolicy.ACCESSIBLE_STATUSES,
                PageRequest.of(0, StudentDashboardServiceImpl.DEFAULT_UNPAGINATED_COURSES_LIMIT)))
                .thenReturn(new PageImpl<>(List.of(p1)));

        LessonProgressRepository.CourseProgressCount count10 = mock(LessonProgressRepository.CourseProgressCount.class);
        when(count10.getCourseId()).thenReturn(10L);
        when(count10.getCompletedCount()).thenReturn(3L);
        when(progressRepository.countCompletedLessonsByCourseForUser(42L, List.of(10L)))
                .thenReturn(List.of(count10));

        LessonProgressRepository.CourseLatestProgress latest10 = mock(LessonProgressRepository.CourseLatestProgress.class);
        when(latest10.getCourseId()).thenReturn(10L);
        when(latest10.getLessonId()).thenReturn(1001L);
        when(latest10.getLessonName()).thenReturn("Lesson 3");
        when(latest10.getLessonSlug()).thenReturn("lesson-3");
        when(progressRepository.findLatestProgressForEachCourseByUserId(42L, List.of(10L)))
                .thenReturn(List.of(latest10));

        List<MyCourseRes> result = studentDashboardService.getMyCourses();

        assertThat(result).hasSize(1);
        MyCourseRes res = result.get(0);
        assertThat(res.getCourseId()).isEqualTo(10L);
        assertThat(res.getCompletedLessons()).isEqualTo(3);
        assertThat(res.getTotalLessons()).isEqualTo(10);
        assertThat(res.getProgressPercent()).isEqualTo(30.0);
        assertThat(res.getLastLessonId()).isEqualTo(1001L);
        assertThat(res.getLastLessonName()).isEqualTo("Lesson 3");

        verify(enrollmentRepository, never()).findByUserIdAndStatusIn(any(), any());
        verify(enrollmentRepository, never()).findByUserId(any());
    }

    @Test
    @DisplayName("getMyCourses(Pageable) returns empty PageResponse without querying progress when no enrollments")
    void getMyCoursesPaged_whenEmpty_skipsProgressQueries() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        PageRequest pageable = PageRequest.of(0, 20);
        when(enrollmentRepository.findAccessibleEnrolledCourses(
                42L, EnrollmentAccessPolicy.ACCESSIBLE_STATUSES, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        PageResponse<MyCourseRes> page = studentDashboardService.getMyCourses(pageable);

        assertThat(page.getData()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        verify(progressRepository, never()).countCompletedLessonsByCourseForUser(any(), any());
        verify(progressRepository, never()).findLatestProgressForEachCourseByUserId(any(), any());
    }

    @Test
    @DisplayName("getMyCourses(Pageable) rejects null or oversized page requests")
    void getMyCoursesPaged_validatesPageable() {
        assertThatThrownBy(() -> studentDashboardService.getMyCourses(null))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.VALIDATION_ERROR);

        assertThatThrownBy(() -> studentDashboardService.getMyCourses(PageRequest.of(0, 101)))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.VALIDATION_ERROR);
    }

    @Test
    @DisplayName("getMyProgressOverview() uses SQL aggregate projections and skips progress count when 0 enrollments")
    void getMyProgressOverview_usesSqlProjectionsAndHandlesZeroEnrollments() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        CourseEnrollmentRepository.EnrollmentOverviewProjection emptyOverview =
                mock(CourseEnrollmentRepository.EnrollmentOverviewProjection.class);
        when(emptyOverview.getTotalEnrolledCourses()).thenReturn(0L);
        when(enrollmentRepository.getAccessibleEnrollmentOverview(42L, EnrollmentAccessPolicy.ACCESSIBLE_STATUSES))
                .thenReturn(emptyOverview);

        MyProgressOverviewRes res = studentDashboardService.getMyProgressOverview();

        assertThat(res.getTotalEnrolledCourses()).isZero();
        assertThat(res.getTotalCompletedLessons()).isZero();
        assertThat(res.getOverallProgressPercent()).isZero();
        verify(progressRepository, never()).countCompletedLessonsInAccessibleCourses(any(), any());
        verify(enrollmentRepository, never()).findByUserIdAndStatusIn(any(), any());
    }

    @Test
    @DisplayName("getMyProgressOverview() computes rounded percentage from SQL aggregate counts")
    void getMyProgressOverview_computesRoundedPercentage() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        CourseEnrollmentRepository.EnrollmentOverviewProjection overview =
                mock(CourseEnrollmentRepository.EnrollmentOverviewProjection.class);
        when(overview.getTotalEnrolledCourses()).thenReturn(3L);
        when(overview.getTotalCourseLessons()).thenReturn(7L);
        when(enrollmentRepository.getAccessibleEnrollmentOverview(42L, EnrollmentAccessPolicy.ACCESSIBLE_STATUSES))
                .thenReturn(overview);
        when(progressRepository.countCompletedLessonsInAccessibleCourses(
                eq(42L), eq(EnrollmentAccessPolicy.ACCESSIBLE_STATUSES)))
                .thenReturn(2L);

        MyProgressOverviewRes res = studentDashboardService.getMyProgressOverview();

        assertThat(res.getTotalEnrolledCourses()).isEqualTo(3L);
        assertThat(res.getTotalCompletedLessons()).isEqualTo(2L);
        // 2 / 7 * 100 = 28.571... -> 28.6
        assertThat(res.getOverallProgressPercent()).isEqualTo(28.6);
    }
}
