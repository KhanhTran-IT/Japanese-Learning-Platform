package com.japaneselearning.module_user.controller;

import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_learning.repository.LessonProgressRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class StudentDashboardIT {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CourseEnrollmentRepository enrollmentRepository;

    @MockBean
    private LessonProgressRepository progressRepository;

    @MockBean
    private CourseRepository courseRepository;

    @MockBean
    private UserRepository userRepository;

    private User student;

    @BeforeEach
    void setUp() {
        student = User.builder().id(1L).email("student@example.com").build();
    }

    private CourseEnrollmentRepository.EnrolledCourseProjection mockCourseProjection(
            Long courseId, String title, String slug, Integer totalLessons) {
        CourseEnrollmentRepository.EnrolledCourseProjection projection =
                mock(CourseEnrollmentRepository.EnrolledCourseProjection.class);
        when(projection.getCourseId()).thenReturn(courseId);
        when(projection.getCourseName()).thenReturn(title);
        when(projection.getSlug()).thenReturn(slug);
        when(projection.getTotalLessons()).thenReturn(totalLessons);
        when(projection.getEnrolledAt()).thenReturn(LocalDateTime.of(2026, 11, 20, 10, 0));
        return projection;
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void getMyProgressOverview_ScopedToEnrolledCourses() throws Exception {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));

        CourseEnrollmentRepository.EnrollmentOverviewProjection overview =
                mock(CourseEnrollmentRepository.EnrollmentOverviewProjection.class);
        when(overview.getTotalEnrolledCourses()).thenReturn(2L);
        when(overview.getTotalCourseLessons()).thenReturn(10L);

        when(enrollmentRepository.getAccessibleEnrollmentOverview(
                eq(1L), eq(EnrollmentAccessPolicy.ACCESSIBLE_STATUSES)))
                .thenReturn(overview);

        when(progressRepository.countCompletedLessonsInAccessibleCourses(
                eq(1L), eq(EnrollmentAccessPolicy.ACCESSIBLE_STATUSES)))
                .thenReturn(4L);

        mockMvc.perform(get("/api/users/me/progress")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.totalEnrolledCourses").value(2))
                .andExpect(jsonPath("$.result.totalCompletedLessons").value(4))
                .andExpect(jsonPath("$.result.overallProgressPercent").value(40.0));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void getMyCourses_OnlyReturnsAccessibleEnrollments() throws Exception {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));

        var course1 = mockCourseProjection(101L, "Course 1", "course-1", 5);
        var course2 = mockCourseProjection(102L, "Course 2", "course-2", 5);

        when(enrollmentRepository.findAccessibleEnrolledCourses(
                eq(1L), eq(EnrollmentAccessPolicy.ACCESSIBLE_STATUSES), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(course1, course2), PageRequest.of(0, 50), 2));
        when(progressRepository.countCompletedLessonsByCourseForUser(eq(1L), eq(List.of(101L, 102L))))
                .thenReturn(List.of());
        when(progressRepository.findLatestProgressForEachCourseByUserId(eq(1L), eq(List.of(101L, 102L))))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/users/me/courses")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.length()").value(2))
                .andExpect(jsonPath("$.result[0].courseId").value(101))
                .andExpect(jsonPath("$.result[1].courseId").value(102));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void getMyCourses_WhenOnlyPausedOrCancelled_ReturnsEmptyList() throws Exception {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));

        when(enrollmentRepository.findAccessibleEnrolledCourses(
                eq(1L), eq(EnrollmentAccessPolicy.ACCESSIBLE_STATUSES), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 50), 0));

        mockMvc.perform(get("/api/users/me/courses")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.length()").value(0));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void getMyCoursesPaged_ReturnsPageResponse() throws Exception {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));

        var course1 = mockCourseProjection(101L, "Course 1", "course-1", 5);
        when(enrollmentRepository.findAccessibleEnrolledCourses(
                eq(1L), eq(EnrollmentAccessPolicy.ACCESSIBLE_STATUSES), eq(PageRequest.of(1, 1))))
                .thenReturn(new PageImpl<>(List.of(course1), PageRequest.of(1, 1), 2));
        when(progressRepository.countCompletedLessonsByCourseForUser(eq(1L), eq(List.of(101L))))
                .thenReturn(List.of());
        when(progressRepository.findLatestProgressForEachCourseByUserId(eq(1L), eq(List.of(101L))))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/users/me/courses/paged")
                .param("page", "1")
                .param("size", "1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.currentPage").value(1))
                .andExpect(jsonPath("$.result.pageSize").value(1))
                .andExpect(jsonPath("$.result.totalPages").value(2))
                .andExpect(jsonPath("$.result.totalElements").value(2))
                .andExpect(jsonPath("$.result.data.length()").value(1))
                .andExpect(jsonPath("$.result.data[0].courseId").value(101));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void getMyCoursesPaged_RejectsOutOfBoundsParameters() throws Exception {
        mockMvc.perform(get("/api/users/me/courses/paged")
                .param("page", "-1")
                .param("size", "20"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/users/me/courses/paged")
                .param("page", "0")
                .param("size", "101"))
                .andExpect(status().isBadRequest());
    }
}
