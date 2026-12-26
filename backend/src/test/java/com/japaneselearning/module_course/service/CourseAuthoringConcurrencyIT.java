package com.japaneselearning.module_course.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_course.dto.LessonCreateReq;
import com.japaneselearning.module_course.dto.LessonRes;
import com.japaneselearning.module_course.dto.LessonUpdateReq;
import com.japaneselearning.module_course.dto.SectionCreateReq;
import com.japaneselearning.module_course.dto.SectionRes;
import com.japaneselearning.module_course.dto.SectionUpdateReq;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.entity.CourseSection;
import com.japaneselearning.module_course.entity.Lesson;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_course.repository.CourseSectionRepository;
import com.japaneselearning.module_course.repository.LessonRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.UserStatus;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class CourseAuthoringConcurrencyIT {

    @Autowired
    private SectionAdminService sectionAdminService;

    @Autowired
    private LessonAdminService lessonAdminService;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseSectionRepository sectionRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private UserRepository userRepository;

    private User teacher;
    private Course course;

    @BeforeEach
    void setUp() {
        teacher = userRepository.save(User.builder()
                .email("authoring_teacher@example.com")
                .fullName("Authoring Teacher")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build());

        course = courseRepository.save(Course.builder()
                .teacher(teacher)
                .title("Concurrent Authoring Course")
                .slug("concurrent-authoring-course")
                .level(CourseLevel.N4)
                .courseType(CourseType.FREE)
                .originalPrice(BigDecimal.ZERO)
                .status(CourseStatus.DRAFT)
                .totalLessons(0)
                .totalDurationMinutes(0)
                .build());

        authenticateAsTeacher();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAsTeacher() {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                teacher.getEmail(),
                "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_TEACHER"))
        ));
        SecurityContextHolder.setContext(context);
    }

    @Test
    @DisplayName("Concurrent createSection allocates unique contiguous sortOrder values 1..N without duplicates")
    void concurrentCreateSection_allocatesUniqueContiguousSortOrders() throws Exception {
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<SectionRes>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                authenticateAsTeacher();
                readyLatch.countDown();
                startLatch.await();
                try {
                    return sectionAdminService.createSection(course.getId(), SectionCreateReq.builder()
                            .title("Concurrent Section " + idx)
                            .build());
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }

        readyLatch.await();
        startLatch.countDown();

        List<SectionRes> created = new ArrayList<>();
        for (Future<SectionRes> f : futures) {
            created.add(f.get());
        }
        pool.shutdown();

        List<Integer> sortOrders = created.stream()
                .map(SectionRes::getSortOrder)
                .sorted()
                .toList();
        assertThat(sortOrders).containsExactlyElementsOf(IntStream.rangeClosed(1, threads).boxed().toList());

        List<CourseSection> persisted = sectionRepository.findByCourseIdOrderBySortOrderAsc(course.getId());
        assertThat(persisted).hasSize(threads);
        assertThat(persisted.stream().map(CourseSection::getSortOrder).toList())
                .containsExactlyElementsOf(IntStream.rangeClosed(1, threads).boxed().toList());
    }

    @Test
    @DisplayName("Concurrent createLesson allocates unique contiguous sortOrder values 1..N and accurate course totals")
    void concurrentCreateLesson_allocatesUniqueContiguousSortOrders() throws Exception {
        SectionRes section = sectionAdminService.createSection(course.getId(), SectionCreateReq.builder()
                .title("Main Section")
                .build());

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<LessonRes>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                authenticateAsTeacher();
                readyLatch.countDown();
                startLatch.await();
                try {
                    return lessonAdminService.createLesson(section.getId(), LessonCreateReq.builder()
                            .title("Concurrent Lesson " + idx)
                            .slug("concurrent-lesson-" + idx)
                            .durationMinutes(5)
                            .build());
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }

        readyLatch.await();
        startLatch.countDown();

        List<LessonRes> created = new ArrayList<>();
        for (Future<LessonRes> f : futures) {
            created.add(f.get());
        }
        pool.shutdown();

        List<Integer> sortOrders = created.stream()
                .map(LessonRes::getSortOrder)
                .sorted()
                .toList();
        assertThat(sortOrders).containsExactlyElementsOf(IntStream.rangeClosed(1, threads).boxed().toList());

        List<Lesson> persisted = lessonRepository.findBySectionIdOrderBySortOrderAsc(section.getId());
        assertThat(persisted).hasSize(threads);
        assertThat(persisted.stream().map(Lesson::getSortOrder).toList())
                .containsExactlyElementsOf(IntStream.rangeClosed(1, threads).boxed().toList());

        Course updatedCourse = courseRepository.findById(course.getId()).orElseThrow();
        assertThat(updatedCourse.getTotalLessons()).isEqualTo(threads);
        assertThat(updatedCourse.getTotalDurationMinutes()).isEqualTo(threads * 5);
    }

    @Test
    @DisplayName("Preserves explicit sortOrder on create/update and leaves no gaps after rollback")
    void explicitSortOrderAndRollbackBehavior() {
        // Explicit sortOrder on create
        SectionRes explicitSection = sectionAdminService.createSection(course.getId(), SectionCreateReq.builder()
                .title("Explicit Section")
                .sortOrder(5)
                .build());
        assertThat(explicitSection.getSortOrder()).isEqualTo(5);

        // Next automatic section gets MAX + 1 = 6
        SectionRes autoSection = sectionAdminService.createSection(course.getId(), SectionCreateReq.builder()
                .title("Auto Section")
                .build());
        assertThat(autoSection.getSortOrder()).isEqualTo(6);

        // Explicit update preserves sortOrder when null and updates when supplied
        SectionRes preserved = sectionAdminService.updateSection(autoSection.getId(), SectionUpdateReq.builder()
                .title("Auto Section Renamed")
                .status(CourseStatus.PUBLISHED)
                .build());
        assertThat(preserved.getSortOrder()).isEqualTo(6);

        SectionRes reordered = sectionAdminService.updateSection(autoSection.getId(), SectionUpdateReq.builder()
                .title("Auto Section Moved")
                .sortOrder(2)
                .status(CourseStatus.PUBLISHED)
                .build());
        assertThat(reordered.getSortOrder()).isEqualTo(2);

        // Lesson explicit sortOrder + rollback on duplicate slug
        LessonRes firstLesson = lessonAdminService.createLesson(explicitSection.getId(), LessonCreateReq.builder()
                .title("First Lesson")
                .slug("first-lesson")
                .sortOrder(10)
                .durationMinutes(10)
                .build());
        assertThat(firstLesson.getSortOrder()).isEqualTo(10);

        // Failed creation due to duplicate slug must roll back cleanly without affecting next sortOrder
        assertThatThrownBy(() -> lessonAdminService.createLesson(explicitSection.getId(), LessonCreateReq.builder()
                .title("Duplicate Slug Lesson")
                .slug("first-lesson")
                .build()))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.LESSON_SLUG_EXISTS);

        LessonRes nextAutoLesson = lessonAdminService.createLesson(explicitSection.getId(), LessonCreateReq.builder()
                .title("Next Auto Lesson")
                .slug("next-auto-lesson")
                .durationMinutes(15)
                .build());
        assertThat(nextAutoLesson.getSortOrder()).isEqualTo(11);

        LessonRes updatedLesson = lessonAdminService.updateLesson(nextAutoLesson.getId(), LessonUpdateReq.builder()
                .title("Next Auto Lesson Updated")
                .slug("next-auto-lesson")
                .isPreview(true)
                .sortOrder(3)
                .status(CourseStatus.PUBLISHED)
                .durationMinutes(20)
                .build());
        assertThat(updatedLesson.getSortOrder()).isEqualTo(3);
    }
}
