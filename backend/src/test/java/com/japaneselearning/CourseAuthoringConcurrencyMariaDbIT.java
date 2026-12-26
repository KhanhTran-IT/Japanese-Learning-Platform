package com.japaneselearning;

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
import com.japaneselearning.module_course.service.LessonAdminService;
import com.japaneselearning.module_course.service.SectionAdminService;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.UserStatus;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Real MariaDB Integration Tests verifying pessimistic parent-row locking
 * for concurrent section and lesson sortOrder allocation under MariaDB REPEATABLE READ.
 */
@SpringBootTest
@ActiveProfiles("mariadb-it")
@EnabledIfEnvironmentVariable(named = "RUN_MARIADB_IT", matches = "true")
public class CourseAuthoringConcurrencyMariaDbIT {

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
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        teacher = userRepository.save(User.builder()
                .email("mariadb_author_" + suffix + "@example.com")
                .fullName("MariaDB Author")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build());

        course = courseRepository.save(Course.builder()
                .teacher(teacher)
                .title("MariaDB Concurrent Course " + suffix)
                .slug("mariadb-concurrent-course-" + suffix)
                .level(CourseLevel.N3)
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
    @DisplayName("MariaDB: Concurrent createSection and createLesson serialize cleanly with unique deterministic sortOrders")
    void concurrentSectionAndLessonCreation_MariaDb_UniqueDeterministicSortOrders() throws Exception {
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch sectionReady = new CountDownLatch(threads);
        CountDownLatch sectionStart = new CountDownLatch(1);
        List<Future<SectionRes>> sectionFutures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            sectionFutures.add(pool.submit(() -> {
                authenticateAsTeacher();
                sectionReady.countDown();
                sectionStart.await();
                try {
                    return sectionAdminService.createSection(course.getId(), SectionCreateReq.builder()
                            .title("MariaDB Section " + idx)
                            .build());
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }

        sectionReady.await();
        sectionStart.countDown();

        List<SectionRes> createdSections = new ArrayList<>();
        for (Future<SectionRes> f : sectionFutures) {
            createdSections.add(f.get());
        }

        assertThat(createdSections.stream().map(SectionRes::getSortOrder).sorted().toList())
                .containsExactlyElementsOf(IntStream.rangeClosed(1, threads).boxed().toList());

        Long targetSectionId = createdSections.get(0).getId();

        CountDownLatch lessonReady = new CountDownLatch(threads);
        CountDownLatch lessonStart = new CountDownLatch(1);
        List<Future<LessonRes>> lessonFutures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            lessonFutures.add(pool.submit(() -> {
                authenticateAsTeacher();
                lessonReady.countDown();
                lessonStart.await();
                try {
                    return lessonAdminService.createLesson(targetSectionId, LessonCreateReq.builder()
                            .title("MariaDB Lesson " + idx)
                            .slug("mariadb-lesson-" + targetSectionId + "-" + idx)
                            .durationMinutes(10)
                            .build());
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }

        lessonReady.await();
        lessonStart.countDown();

        List<LessonRes> createdLessons = new ArrayList<>();
        for (Future<LessonRes> f : lessonFutures) {
            createdLessons.add(f.get());
        }
        pool.shutdown();

        assertThat(createdLessons.stream().map(LessonRes::getSortOrder).sorted().toList())
                .containsExactlyElementsOf(IntStream.rangeClosed(1, threads).boxed().toList());

        List<CourseSection> persistedSections = sectionRepository.findByCourseIdOrderBySortOrderAsc(course.getId());
        assertThat(persistedSections.stream().map(CourseSection::getSortOrder).toList())
                .containsExactlyElementsOf(IntStream.rangeClosed(1, threads).boxed().toList());

        List<Lesson> persistedLessons = lessonRepository.findBySectionIdOrderBySortOrderAsc(targetSectionId);
        assertThat(persistedLessons.stream().map(Lesson::getSortOrder).toList())
                .containsExactlyElementsOf(IntStream.rangeClosed(1, threads).boxed().toList());
    }

    @Test
    @DisplayName("MariaDB: Preserves explicit sortOrder updates and rolls back failed creation cleanly")
    void explicitSortOrderUpdatesAndRollback_MariaDb() {
        SectionRes s1 = sectionAdminService.createSection(course.getId(), SectionCreateReq.builder()
                .title("Section 1")
                .sortOrder(5)
                .build());
        assertThat(s1.getSortOrder()).isEqualTo(5);

        SectionRes s1Updated = sectionAdminService.updateSection(s1.getId(), SectionUpdateReq.builder()
                .title("Section 1 Updated")
                .sortOrder(2)
                .status(CourseStatus.PUBLISHED)
                .build());
        assertThat(s1Updated.getSortOrder()).isEqualTo(2);

        LessonRes l1 = lessonAdminService.createLesson(s1.getId(), LessonCreateReq.builder()
                .title("Lesson 1")
                .slug("mdb-lesson-" + course.getId() + "-1")
                .sortOrder(7)
                .durationMinutes(12)
                .build());
        assertThat(l1.getSortOrder()).isEqualTo(7);

        assertThatThrownBy(() -> lessonAdminService.createLesson(s1.getId(), LessonCreateReq.builder()
                .title("Duplicate")
                .slug("mdb-lesson-" + course.getId() + "-1")
                .build()))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.LESSON_SLUG_EXISTS);

        LessonRes l2 = lessonAdminService.createLesson(s1.getId(), LessonCreateReq.builder()
                .title("Lesson 2")
                .slug("mdb-lesson-" + course.getId() + "-2")
                .durationMinutes(8)
                .build());
        assertThat(l2.getSortOrder()).isEqualTo(8);

        LessonRes l2Updated = lessonAdminService.updateLesson(l2.getId(), LessonUpdateReq.builder()
                .title("Lesson 2 Updated")
                .slug("mdb-lesson-" + course.getId() + "-2")
                .isPreview(false)
                .sortOrder(1)
                .status(CourseStatus.PUBLISHED)
                .durationMinutes(8)
                .build());
        assertThat(l2Updated.getSortOrder()).isEqualTo(1);
    }
}
