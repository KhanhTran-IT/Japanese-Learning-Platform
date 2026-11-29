package com.japaneselearning.module_user.service;

import com.japaneselearning.common.response.PageResponse;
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
import com.japaneselearning.module_learning.dto.MyCourseRes;
import com.japaneselearning.module_learning.dto.MyProgressOverviewRes;
import com.japaneselearning.module_learning.entity.LessonProgress;
import com.japaneselearning.module_learning.repository.LessonProgressRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.UserStatus;
import com.japaneselearning.module_user.repository.UserRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class StudentDashboardPerformanceAndCorrectnessIT {

    @Autowired
    private StudentDashboardService studentDashboardService;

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

    private User targetStudent;
    private User otherStudent;

    @BeforeEach
    void setUp() {
        progressRepository.deleteAll();
        enrollmentRepository.deleteAll();
        lessonRepository.deleteAll();
        sectionRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        targetStudent = userRepository.saveAndFlush(User.builder()
                .email("heavy_student@example.com")
                .fullName("Heavy Student")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .level(1)
                .currentStreak(0)
                .build());

        otherStudent = userRepository.saveAndFlush(User.builder()
                .email("other_student@example.com")
                .fullName("Other Student")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .level(1)
                .currentStreak(0)
                .build());

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(targetStudent.getEmail(), "password"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Large-dataset dashboard: O(1) SQL queries, bounded response, deterministic pagination, policy & user isolation")
    void largeDataset_preservesCorrectnessIsolationAndBoundedPerformance() {
        final int accessibleCount = 120;
        final int pausedCount = 15;
        final int cancelledCount = 10;
        final int lessonsPerCourse = 4;

        List<Course> allCourses = new ArrayList<>();
        for (int i = 0; i < accessibleCount + pausedCount + cancelledCount; i++) {
            allCourses.add(Course.builder()
                    .teacher(otherStudent)
                    .title("Course " + i)
                    .slug("course-perf-" + i)
                    .level(CourseLevel.N5)
                    .courseType(CourseType.FREE)
                    .originalPrice(BigDecimal.ZERO)
                    .salePrice(BigDecimal.ZERO)
                    .status(CourseStatus.PUBLISHED)
                    .totalLessons(lessonsPerCourse)
                    .build());
        }
        allCourses = courseRepository.saveAllAndFlush(allCourses);

        List<CourseSection> sections = new ArrayList<>();
        for (Course course : allCourses) {
            sections.add(CourseSection.builder()
                    .course(course)
                    .title("Section 1")
                    .sortOrder(1)
                    .status(CourseStatus.PUBLISHED)
                    .build());
        }
        sections = sectionRepository.saveAllAndFlush(sections);

        // Create 2 lessons for the first 30 accessible courses + 1 paused course to test progress aggregation
        List<Lesson> trackedLessons = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            Course course = allCourses.get(i);
            CourseSection section = sections.get(i);
            trackedLessons.add(Lesson.builder()
                    .course(course)
                    .section(section)
                    .title("L1-" + i)
                    .slug("l1-" + i)
                    .sortOrder(1)
                    .status(CourseStatus.PUBLISHED)
                    .build());
            trackedLessons.add(Lesson.builder()
                    .course(course)
                    .section(section)
                    .title("L2-" + i)
                    .slug("l2-" + i)
                    .sortOrder(2)
                    .status(CourseStatus.PUBLISHED)
                    .build());
        }
        // Also add a lesson for a PAUSED course (index accessibleCount) to ensure its progress is excluded from overview
        trackedLessons.add(Lesson.builder()
                .course(allCourses.get(accessibleCount))
                .section(sections.get(accessibleCount))
                .title("Paused Lesson")
                .slug("paused-lesson")
                .sortOrder(1)
                .status(CourseStatus.PUBLISHED)
                .build());
        trackedLessons = lessonRepository.saveAllAndFlush(trackedLessons);

        LocalDateTime baseTime = LocalDateTime.of(2026, 11, 1, 10, 0);
        List<CourseEnrollment> enrollments = new ArrayList<>();
        for (int i = 0; i < accessibleCount; i++) {
            EnrollmentStatus status = (i % 5 == 0) ? EnrollmentStatus.COMPLETED : EnrollmentStatus.ACTIVE;
            // Deliberately share timestamps across pairs to exercise deterministic id DESC tie-breaking
            LocalDateTime enrolledAt = baseTime.plusMinutes(i / 2);
            enrollments.add(CourseEnrollment.builder()
                    .user(targetStudent)
                    .course(allCourses.get(i))
                    .status(status)
                    .enrolledAt(enrolledAt)
                    .build());
        }
        for (int i = accessibleCount; i < accessibleCount + pausedCount; i++) {
            enrollments.add(CourseEnrollment.builder()
                    .user(targetStudent)
                    .course(allCourses.get(i))
                    .status(EnrollmentStatus.PAUSED)
                    .enrolledAt(baseTime.plusDays(1))
                    .build());
        }
        for (int i = accessibleCount + pausedCount; i < accessibleCount + pausedCount + cancelledCount; i++) {
            enrollments.add(CourseEnrollment.builder()
                    .user(targetStudent)
                    .course(allCourses.get(i))
                    .status(EnrollmentStatus.CANCELLED)
                    .enrolledAt(baseTime.plusDays(1))
                    .build());
        }
        // Other user enrollments on the same courses must remain isolated
        for (int i = 0; i < 20; i++) {
            enrollments.add(CourseEnrollment.builder()
                    .user(otherStudent)
                    .course(allCourses.get(i))
                    .status(EnrollmentStatus.ACTIVE)
                    .enrolledAt(baseTime.plusDays(2))
                    .build());
        }
        enrollmentRepository.saveAllAndFlush(enrollments);

        // Mark 1 completed lesson + 1 incomplete lesson on each of the first 30 accessible courses => 30 completed
        List<LessonProgress> progresses = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            Lesson l1 = trackedLessons.get(i * 2);
            Lesson l2 = trackedLessons.get(i * 2 + 1);
            progresses.add(LessonProgress.builder()
                    .user(targetStudent)
                    .lesson(l1)
                    .isCompleted(true)
                    .watchedPercent(100.0)
                    .completedAt(baseTime.plusHours(1))
                    .build());
            progresses.add(LessonProgress.builder()
                    .user(targetStudent)
                    .lesson(l2)
                    .isCompleted(false)
                    .watchedPercent(50.0)
                    .build());
            // Other user completed both lessons — must NOT leak into targetStudent's counts
            progresses.add(LessonProgress.builder()
                    .user(otherStudent)
                    .lesson(l1)
                    .isCompleted(true)
                    .watchedPercent(100.0)
                    .build());
            progresses.add(LessonProgress.builder()
                    .user(otherStudent)
                    .lesson(l2)
                    .isCompleted(true)
                    .watchedPercent(100.0)
                    .build());
        }
        // Target student completed a lesson in a PAUSED course — must be excluded from overview
        progresses.add(LessonProgress.builder()
                .user(targetStudent)
                .lesson(trackedLessons.get(trackedLessons.size() - 1))
                .isCompleted(true)
                .watchedPercent(100.0)
                .build());
        progressRepository.saveAllAndFlush(progresses);

        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        // 1. Verify overview uses O(1) SQL queries and accurate counts
        MyProgressOverviewRes overview = studentDashboardService.getMyProgressOverview();
        long overviewQueries = stats.getPrepareStatementCount();

        assertThat(overview.getTotalEnrolledCourses()).isEqualTo(accessibleCount);
        assertThat(overview.getTotalCompletedLessons()).isEqualTo(30L);
        // 30 / (120 * 4) = 30 / 480 = 6.25% -> rounded to 1 decimal = 6.3%
        assertThat(overview.getOverallProgressPercent()).isEqualTo(6.3);
        assertThat(overviewQueries).isLessThanOrEqualTo(3L); // user lookup + overview projection + completed count

        // 2. Verify unpaginated getMyCourses() is bounded at 50 items and O(1) queries
        stats.clear();
        List<MyCourseRes> boundedCourses = studentDashboardService.getMyCourses();
        long boundedCoursesQueries = stats.getPrepareStatementCount();

        assertThat(boundedCourses).hasSize(StudentDashboardServiceImpl.DEFAULT_UNPAGINATED_COURSES_LIMIT);
        assertThat(boundedCoursesQueries).isLessThanOrEqualTo(5L);

        // 3. Verify paginated getMyCourses(Pageable) walks all 120 accessible courses with zero duplicates/gaps
        Set<Long> seenCourseIds = new HashSet<>();
        int pageSize = 25;
        int totalPages = (int) Math.ceil((double) accessibleCount / pageSize);
        for (int page = 0; page < totalPages; page++) {
            stats.clear();
            PageResponse<MyCourseRes> res = studentDashboardService.getMyCourses(PageRequest.of(page, pageSize));
            long pageQueries = stats.getPrepareStatementCount();

            assertThat(res.getCurrentPage()).isEqualTo(page);
            assertThat(res.getPageSize()).isEqualTo(pageSize);
            assertThat(res.getTotalElements()).isEqualTo(accessibleCount);
            assertThat(res.getTotalPages()).isEqualTo(totalPages);
            assertThat(pageQueries).isLessThanOrEqualTo(5L);

            for (MyCourseRes course : res.getData()) {
                assertThat(seenCourseIds.add(course.getCourseId()))
                        .as("Duplicate courseId across pages: %s", course.getCourseId())
                        .isTrue();
            }
        }
        assertThat(seenCourseIds).hasSize(accessibleCount);
    }
}
