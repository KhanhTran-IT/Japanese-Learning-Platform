package com.japaneselearning.module_learning.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.entity.CourseSection;
import com.japaneselearning.module_course.entity.Lesson;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.repository.CourseSectionRepository;
import com.japaneselearning.module_course.repository.LessonRepository;
import com.japaneselearning.module_course.repository.LessonResourceRepository;
import com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_leaderboard.service.ScoringService;
import com.japaneselearning.module_learning.dto.LearningCurriculumRes;
import com.japaneselearning.module_learning.repository.LessonProgressRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LearningServiceImplTest {

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private LessonProgressRepository progressRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private LessonResourceRepository resourceRepository;

    @Mock
    private CourseSectionRepository sectionRepository;

    @Mock
    private ScoringService scoringService;

    private LearningServiceImpl learningService;
    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        learningService = new LearningServiceImpl(
                lessonRepository,
                enrollmentRepository,
                progressRepository,
                userRepository,
                resourceRepository,
                sectionRepository,
                scoringService,
                Clock.systemUTC()
        );

        student = User.builder().id(10L).email("student@example.com").build();
        course = Course.builder()
                .id(100L)
                .title("JLPT N3 Complete")
                .slug("jlpt-n3-complete")
                .status(CourseStatus.PUBLISHED)
                .build();

        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getName()).thenReturn(student.getEmail());
        SecurityContext ctx = mock(SecurityContext.class);
        lenient().when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
        lenient().when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Uses lightweight projections and calculates cross-section previous/next navigation in single pass")
    void getLessonCurriculum_usesProjectionsAndCrossSectionNavigation() {
        CourseSection section1 = CourseSection.builder().id(1L).course(course).title("Section 1").sortOrder(1).status(CourseStatus.PUBLISHED).build();
        CourseSection section2 = CourseSection.builder().id(2L).course(course).title("Section 2").sortOrder(2).status(CourseStatus.PUBLISHED).build();
        Lesson lesson11 = Lesson.builder().id(11L).course(course).section(section1).title("L1.1").sortOrder(1).status(CourseStatus.PUBLISHED).isPreview(false).build();
        Lesson lesson21 = Lesson.builder().id(21L).course(course).section(section2).title("L2.1").sortOrder(1).status(CourseStatus.PUBLISHED).isPreview(false).build();

        when(lessonRepository.findById(21L)).thenReturn(Optional.of(lesson21));
        when(enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(
                student.getId(), course.getId(), EnrollmentAccessPolicy.ACCESSIBLE_STATUSES))
                .thenReturn(true);

        when(sectionRepository.findPublishedCurriculumSectionsByCourseId(course.getId(), CourseStatus.PUBLISHED))
                .thenReturn(List.of(
                        sectionProjection(1L, "Section 1", 1),
                        sectionProjection(2L, "Section 2", 2),
                        sectionProjection(3L, "Empty Section 3", 3)
                ));

        when(lessonRepository.findPublishedCurriculumLessonsByCourseId(
                course.getId(), CourseStatus.PUBLISHED, CourseStatus.PUBLISHED))
                .thenReturn(List.of(
                        lessonProjection(11L, 1L, "L1.1", 1, 10, true),
                        lessonProjection(12L, 1L, "L1.2", 2, 15, false),
                        lessonProjection(21L, 2L, "L2.1", 1, 20, false),
                        lessonProjection(22L, 2L, "L2.2", 2, 25, false)
                ));

        when(progressRepository.findProgressSummariesByUserIdAndCourseId(student.getId(), course.getId()))
                .thenReturn(List.of(
                        progressProjection(11L, true, 100.0),
                        progressProjection(21L, false, 45.5)
                ));

        LearningCurriculumRes res = learningService.getLessonCurriculum(21L);

        assertThat(res.getCourseId()).isEqualTo(100L);
        assertThat(res.getCourseTitle()).isEqualTo("JLPT N3 Complete");
        assertThat(res.getCourseSlug()).isEqualTo("jlpt-n3-complete");
        assertThat(res.getCurrentLessonId()).isEqualTo(21L);
        assertThat(res.getPreviousLessonId()).isEqualTo(12L);
        assertThat(res.getNextLessonId()).isEqualTo(22L);
        assertThat(res.getSections()).hasSize(3);

        assertThat(res.getSections().get(0).getLessons()).hasSize(2);
        assertThat(res.getSections().get(0).getLessons().get(0).getIsCompleted()).isTrue();
        assertThat(res.getSections().get(0).getLessons().get(0).getWatchedPercent()).isEqualTo(100.0);
        assertThat(res.getSections().get(0).getLessons().get(1).getIsCompleted()).isFalse();
        assertThat(res.getSections().get(0).getLessons().get(1).getWatchedPercent()).isEqualTo(0.0);

        assertThat(res.getSections().get(1).getLessons()).hasSize(2);
        assertThat(res.getSections().get(1).getLessons().get(0).getWatchedPercent()).isEqualTo(45.5);

        assertThat(res.getSections().get(2).getLessons()).isEmpty();

        // Ensure legacy heavy entity methods are never invoked by getLessonCurriculum
        verify(sectionRepository, never()).findByCourseIdAndStatusOrderBySortOrderAsc(any(), any());
        verify(lessonRepository, never()).findByCourseIdAndStatusAndSectionStatusOrderBySortOrderAsc(any(), any(), any());
        verify(progressRepository, never()).findByUserIdAndLessonCourseId(any(), any());
    }

    @Test
    @DisplayName("Handles first and last lesson boundaries and preview access without enrollment")
    void getLessonCurriculum_boundaryNavigationAndPreviewAccess() {
        CourseSection section1 = CourseSection.builder().id(1L).course(course).title("Section 1").sortOrder(1).status(CourseStatus.PUBLISHED).build();
        Lesson previewLesson = Lesson.builder().id(11L).course(course).section(section1).title("Preview").sortOrder(1).status(CourseStatus.PUBLISHED).isPreview(true).build();

        when(lessonRepository.findById(11L)).thenReturn(Optional.of(previewLesson));
        when(sectionRepository.findPublishedCurriculumSectionsByCourseId(course.getId(), CourseStatus.PUBLISHED))
                .thenReturn(List.of(sectionProjection(1L, "Section 1", 1)));
        when(lessonRepository.findPublishedCurriculumLessonsByCourseId(
                course.getId(), CourseStatus.PUBLISHED, CourseStatus.PUBLISHED))
                .thenReturn(List.of(lessonProjection(11L, 1L, "Preview", 1, 5, true)));
        when(progressRepository.findProgressSummariesByUserIdAndCourseId(student.getId(), course.getId()))
                .thenReturn(List.of());

        LearningCurriculumRes res = learningService.getLessonCurriculum(11L);

        assertThat(res.getPreviousLessonId()).isNull();
        assertThat(res.getNextLessonId()).isNull();
        verify(enrollmentRepository, never()).existsByUserIdAndCourseIdAndStatusIn(any(), any(), any());
    }

    @Test
    @DisplayName("Rejects non-enrolled student for non-preview lesson")
    void getLessonCurriculum_rejectsUnenrolledNonPreview() {
        CourseSection section1 = CourseSection.builder().id(1L).course(course).title("Section 1").sortOrder(1).status(CourseStatus.PUBLISHED).build();
        Lesson lockedLesson = Lesson.builder().id(11L).course(course).section(section1).title("Locked").sortOrder(1).status(CourseStatus.PUBLISHED).isPreview(false).build();

        when(lessonRepository.findById(11L)).thenReturn(Optional.of(lockedLesson));
        when(enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(
                student.getId(), course.getId(), EnrollmentAccessPolicy.ACCESSIBLE_STATUSES))
                .thenReturn(false);

        assertThatThrownBy(() -> learningService.getLessonCurriculum(11L))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN_ACCESS);
    }

    private CourseSectionRepository.SectionCurriculumProjection sectionProjection(Long id, String title, Integer sortOrder) {
        return new CourseSectionRepository.SectionCurriculumProjection() {
            @Override public Long getId() { return id; }
            @Override public String getTitle() { return title; }
            @Override public Integer getSortOrder() { return sortOrder; }
        };
    }

    private LessonRepository.LessonCurriculumProjection lessonProjection(
            Long id, Long sectionId, String title, Integer sortOrder, Integer durationMinutes, Boolean isPreview) {
        return new LessonRepository.LessonCurriculumProjection() {
            @Override public Long getId() { return id; }
            @Override public Long getSectionId() { return sectionId; }
            @Override public String getTitle() { return title; }
            @Override public Integer getSortOrder() { return sortOrder; }
            @Override public Integer getDurationMinutes() { return durationMinutes; }
            @Override public Boolean getIsPreview() { return isPreview; }
        };
    }

    private LessonProgressRepository.LessonProgressSummaryProjection progressProjection(
            Long lessonId, Boolean isCompleted, Double watchedPercent) {
        return new LessonProgressRepository.LessonProgressSummaryProjection() {
            @Override public Long getLessonId() { return lessonId; }
            @Override public Boolean getIsCompleted() { return isCompleted; }
            @Override public Double getWatchedPercent() { return watchedPercent; }
        };
    }
}
