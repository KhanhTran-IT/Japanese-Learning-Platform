package com.japaneselearning.module_learning.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.entity.CourseSection;
import com.japaneselearning.module_course.entity.Lesson;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_course.repository.CourseSectionRepository;
import com.japaneselearning.module_course.repository.LessonRepository;
import com.japaneselearning.module_enrollment.entity.CourseEnrollment;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_learning.dto.LearningCurriculumRes;
import com.japaneselearning.module_learning.dto.LearningLessonItemRes;
import com.japaneselearning.module_learning.dto.LearningSectionRes;
import com.japaneselearning.module_learning.entity.LessonProgress;
import com.japaneselearning.module_learning.repository.LessonProgressRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LearningCurriculumPerformanceAndCorrectnessIT {

    @Autowired
    private LearningService learningService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseSectionRepository sectionRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private CourseEnrollmentRepository enrollmentRepository;

    @Autowired
    private LessonProgressRepository progressRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private EntityManager entityManager;

    private User teacher;
    private User enrolledStudent;
    private User otherStudent;
    private Course largeCourse;
    private List<Lesson> orderedPublishedLessons;
    private Lesson draftLessonInPublishedSection;
    private Lesson publishedLessonInDraftSection;

    @BeforeEach
    void setUp() {
        progressRepository.deleteAll();
        enrollmentRepository.deleteAll();
        lessonRepository.deleteAll();
        sectionRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        teacher = userRepository.save(User.builder()
                .email("teacher-curriculum@test.local")
                .passwordHash("hashed")
                .fullName("Curriculum Teacher")
                .build());

        enrolledStudent = userRepository.save(User.builder()
                .email("student-curriculum@test.local")
                .passwordHash("hashed")
                .fullName("Enrolled Student")
                .build());

        otherStudent = userRepository.save(User.builder()
                .email("other-curriculum@test.local")
                .passwordHash("hashed")
                .fullName("Other Student")
                .build());

        largeCourse = courseRepository.save(Course.builder()
                .title("Large JLPT Master Course")
                .slug("large-jlpt-master-course")
                .description("Course with many sections and lessons")
                .level(CourseLevel.N3)
                .courseType(CourseType.PAID)
                .originalPrice(BigDecimal.valueOf(100000))
                .status(CourseStatus.PUBLISHED)
                .teacher(teacher)
                .build());

        enrollmentRepository.save(CourseEnrollment.builder()
                .user(enrolledStudent)
                .course(largeCourse)
                .status(EnrollmentStatus.ACTIVE)
                .enrolledAt(LocalDateTime.now().minusDays(1))
                .build());

        orderedPublishedLessons = new ArrayList<>();
        // 25 published sections x 10 published lessons = 250 published lessons
        // Each section reuses sortOrder 1..10 to verify section-aware navigation ordering
        for (int s = 1; s <= 25; s++) {
            CourseSection section = sectionRepository.save(CourseSection.builder()
                    .course(largeCourse)
                    .title("Published Section " + s)
                    .sortOrder(s)
                    .status(CourseStatus.PUBLISHED)
                    .build());

            List<Lesson> sectionLessons = new ArrayList<>();
            for (int l = 1; l <= 10; l++) {
                sectionLessons.add(Lesson.builder()
                        .course(largeCourse)
                        .section(section)
                        .title("S" + s + " Lesson " + l)
                        .slug("s" + s + "-lesson-" + l)
                        .content("Heavy content ".repeat(50))
                        .sortOrder(l)
                        .durationMinutes(10 + l)
                        .isPreview(s == 1 && l == 1)
                        .status(CourseStatus.PUBLISHED)
                        .build());
            }
            List<Lesson> savedLessons = lessonRepository.saveAll(sectionLessons);
            orderedPublishedLessons.addAll(savedLessons);

            if (s == 1) {
                draftLessonInPublishedSection = lessonRepository.save(Lesson.builder()
                        .course(largeCourse)
                        .section(section)
                        .title("Draft Lesson Hidden")
                        .slug("draft-lesson-hidden")
                        .content("Draft")
                        .sortOrder(99)
                        .durationMinutes(5)
                        .isPreview(false)
                        .status(CourseStatus.DRAFT)
                        .build());
            }
        }

        // Draft section with a published lesson inside (must be excluded from curriculum and access)
        CourseSection draftSection = sectionRepository.save(CourseSection.builder()
                .course(largeCourse)
                .title("Draft Section")
                .sortOrder(26)
                .status(CourseStatus.DRAFT)
                .build());

        publishedLessonInDraftSection = lessonRepository.save(Lesson.builder()
                .course(largeCourse)
                .section(draftSection)
                .title("Published Lesson In Draft Section")
                .slug("published-lesson-in-draft-section")
                .content("Hidden")
                .sortOrder(1)
                .durationMinutes(12)
                .isPreview(false)
                .status(CourseStatus.PUBLISHED)
                .build());

        // Progress for enrolled student on several lessons, plus progress for otherStudent (must stay isolated)
        progressRepository.save(LessonProgress.builder()
                .user(enrolledStudent)
                .lesson(orderedPublishedLessons.get(0))
                .isCompleted(true)
                .watchedPercent(100.0)
                .completedAt(LocalDateTime.now().minusHours(2))
                .build());
        progressRepository.save(LessonProgress.builder()
                .user(enrolledStudent)
                .lesson(orderedPublishedLessons.get(10)) // First lesson of Section 2
                .isCompleted(false)
                .watchedPercent(62.5)
                .build());
        progressRepository.save(LessonProgress.builder()
                .user(otherStudent)
                .lesson(orderedPublishedLessons.get(1))
                .isCompleted(true)
                .watchedPercent(100.0)
                .completedAt(LocalDateTime.now().minusHours(1))
                .build());

        entityManager.flush();
        entityManager.clear();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "N/A", List.of())
        );
    }

    @Test
    @Transactional
    @DisplayName("Returns bounded curriculum page in O(1) SQL queries with exact cross-section navigation and user progress isolation")
    void largeCourseCurriculum_constantQueryCountAndExactOrdering() {
        authenticateAs(enrolledStudent.getEmail());

        // Target first lesson of Section 2 (index 10, sortOrder = 1)
        // Previous MUST be last lesson of Section 1 (index 9, sortOrder = 10)
        // Next MUST be second lesson of Section 2 (index 11, sortOrder = 2)
        Lesson targetLesson = orderedPublishedLessons.get(10);
        Lesson expectedPrev = orderedPublishedLessons.get(9);
        Lesson expectedNext = orderedPublishedLessons.get(11);

        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);
        stats.clear();

        LearningCurriculumRes res = learningService.getLessonCurriculum(targetLesson.getId(), 0, 50);

        long queryCount = stats.getPrepareStatementCount();
        // Expect <= 8 bounded statements: lesson, user, enrollment, prev, next, page+count, progress(IN pageIds)
        assertThat(queryCount).isLessThanOrEqualTo(8L);

        assertThat(res.getCourseId()).isEqualTo(largeCourse.getId());
        assertThat(res.getCourseTitle()).isEqualTo("Large JLPT Master Course");
        assertThat(res.getCourseSlug()).isEqualTo("large-jlpt-master-course");
        assertThat(res.getCurrentLessonId()).isEqualTo(targetLesson.getId());
        assertThat(res.getPreviousLessonId()).isEqualTo(expectedPrev.getId());
        assertThat(res.getNextLessonId()).isEqualTo(expectedNext.getId());
        assertThat(res.getCurrentPage()).isEqualTo(0);
        assertThat(res.getPageSize()).isEqualTo(50);
        assertThat(res.getTotalPages()).isEqualTo(5);
        assertThat(res.getTotalElements()).isEqualTo(250L);

        // Page 0 with size 50 covers only the first 5 sections (5 * 10 = 50 lessons), not all 250!
        assertThat(res.getSections()).hasSize(5);
        int returnedLessons = res.getSections().stream()
                .mapToInt(s -> s.getLessons().size())
                .sum();
        assertThat(returnedLessons).isEqualTo(50);

        // Verify draft section and draft lesson are excluded
        List<Long> allReturnedLessonIds = res.getSections().stream()
                .flatMap(s -> s.getLessons().stream())
                .map(LearningLessonItemRes::getId)
                .toList();
        assertThat(allReturnedLessonIds)
                .doesNotContain(draftLessonInPublishedSection.getId(), publishedLessonInDraftSection.getId());

        // Verify progress mapping & isolation from otherStudent
        LearningSectionRes section1 = res.getSections().get(0);
        assertThat(section1.getLessons().get(0).getIsCompleted()).isTrue();
        assertThat(section1.getLessons().get(0).getWatchedPercent()).isEqualTo(100.0);
        assertThat(section1.getLessons().get(1).getIsCompleted()).isFalse();
        assertThat(section1.getLessons().get(1).getWatchedPercent()).isEqualTo(0.0);

        LearningSectionRes section2 = res.getSections().get(1);
        assertThat(section2.getLessons().get(0).getIsCompleted()).isFalse();
        assertThat(section2.getLessons().get(0).getWatchedPercent()).isEqualTo(62.5);

        // When page is omitted (null) for a lesson on page 2 (index 105), service resolves page 2 automatically
        Lesson deepLesson = orderedPublishedLessons.get(105);
        LearningCurriculumRes autoPagedRes = learningService.getLessonCurriculum(deepLesson.getId());
        assertThat(autoPagedRes.getCurrentPage()).isEqualTo(2);
        assertThat(autoPagedRes.getPreviousLessonId()).isEqualTo(orderedPublishedLessons.get(104).getId());
        assertThat(autoPagedRes.getNextLessonId()).isEqualTo(orderedPublishedLessons.get(106).getId());
        assertThat(autoPagedRes.getSections().stream().flatMap(s -> s.getLessons().stream()).map(LearningLessonItemRes::getId))
                .contains(deepLesson.getId())
                .hasSize(50);
    }

    @Test
    @Transactional
    @DisplayName("Blocks access to draft lesson or lesson inside draft section and blocks unenrolled access to non-preview")
    void enforcesPublicationAndEnrollmentRules() {
        authenticateAs(enrolledStudent.getEmail());

        assertThatThrownBy(() -> learningService.getLessonCurriculum(draftLessonInPublishedSection.getId()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LESSON_NOT_FOUND);

        assertThatThrownBy(() -> learningService.getLessonCurriculum(publishedLessonInDraftSection.getId()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LESSON_NOT_FOUND);

        authenticateAs(otherStudent.getEmail());

        // Unenrolled user CAN access preview lesson
        LearningCurriculumRes previewRes = learningService.getLessonCurriculum(orderedPublishedLessons.get(0).getId());
        assertThat(previewRes.getPreviousLessonId()).isNull();
        assertThat(previewRes.getNextLessonId()).isEqualTo(orderedPublishedLessons.get(1).getId());

        // Unenrolled user CANNOT access non-preview lesson
        assertThatThrownBy(() -> learningService.getLessonCurriculum(orderedPublishedLessons.get(1).getId()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN_ACCESS);
    }
}
