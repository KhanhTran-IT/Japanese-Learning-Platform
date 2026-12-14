package com.japaneselearning.module_course.service;

import com.japaneselearning.module_course.dto.publics.CourseDetailPublicRes;
import com.japaneselearning.module_course.dto.publics.LessonPublicRes;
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
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.UserStatus;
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
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CourseDetailCurriculumPerformanceAndSecurityIT {

    @Autowired
    private CoursePublicService coursePublicService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseSectionRepository sectionRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private CourseEnrollmentRepository enrollmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private EntityManager entityManager;

    private Course largeCourse;
    private Course draftCourse;
    private User enrolledStudent;
    private Lesson draftLesson;
    private Lesson lessonInDraftSection;

    @BeforeEach
    void setUp() {
        enrollmentRepository.deleteAll();
        lessonRepository.deleteAll();
        sectionRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        User teacher = userRepository.save(User.builder()
                .email("teacher-public-perf@test.local")
                .passwordHash("hashed")
                .fullName("Public Perf Teacher")
                .status(UserStatus.ACTIVE)
                .build());

        enrolledStudent = userRepository.save(User.builder()
                .email("student-public-perf@test.local")
                .passwordHash("hashed")
                .fullName("Enrolled Student")
                .status(UserStatus.ACTIVE)
                .build());

        largeCourse = courseRepository.save(Course.builder()
                .teacher(teacher)
                .title("Large Public JLPT Course")
                .slug("large-public-jlpt-course")
                .shortDescription("300 lessons across 20 sections")
                .level(CourseLevel.N2)
                .courseType(CourseType.PAID)
                .originalPrice(BigDecimal.valueOf(990000))
                .status(CourseStatus.PUBLISHED)
                .totalLessons(300)
                .build());

        draftCourse = courseRepository.save(Course.builder()
                .teacher(teacher)
                .title("Draft Course")
                .slug("draft-public-course")
                .level(CourseLevel.N5)
                .courseType(CourseType.FREE)
                .status(CourseStatus.DRAFT)
                .build());

        enrollmentRepository.save(CourseEnrollment.builder()
                .user(enrolledStudent)
                .course(largeCourse)
                .status(EnrollmentStatus.ACTIVE)
                .enrolledAt(LocalDateTime.now().minusDays(1))
                .build());

        String protectedLongContent = "SECRET_PAID_LESSON_CONTENT_".repeat(200);
        for (int s = 1; s <= 20; s++) {
            CourseSection section = sectionRepository.save(CourseSection.builder()
                    .course(largeCourse)
                    .title("Section " + s)
                    .description("Section description " + s)
                    .sortOrder(s)
                    .status(CourseStatus.PUBLISHED)
                    .build());

            List<Lesson> batch = new ArrayList<>();
            for (int l = 1; l <= 15; l++) {
                boolean isPreview = (s == 1 && l <= 2);
                batch.add(Lesson.builder()
                        .course(largeCourse)
                        .section(section)
                        .title("S" + s + " L" + l)
                        .slug("s" + s + "-l" + l + "-" + UUID.randomUUID().toString().substring(0, 6))
                        .content(isPreview ? "PUBLIC_PREVIEW_CONTENT_" + l : protectedLongContent)
                        .videoUrl(isPreview ? "https://cdn.example.com/preview-" + l + ".mp4" : "https://cdn.example.com/protected-" + s + "-" + l + ".mp4")
                        .sortOrder(l)
                        .durationMinutes(10 + l)
                        .isPreview(isPreview)
                        .status(CourseStatus.PUBLISHED)
                        .build());
            }
            lessonRepository.saveAll(batch);

            if (s == 1) {
                draftLesson = lessonRepository.save(Lesson.builder()
                        .course(largeCourse)
                        .section(section)
                        .title("Draft Hidden Lesson")
                        .slug("draft-hidden-lesson")
                        .content("SECRET_DRAFT")
                        .sortOrder(99)
                        .durationMinutes(5)
                        .isPreview(true)
                        .status(CourseStatus.DRAFT)
                        .build());
            }
        }

        CourseSection draftSection = sectionRepository.save(CourseSection.builder()
                .course(largeCourse)
                .title("Draft Section")
                .sortOrder(21)
                .status(CourseStatus.DRAFT)
                .build());

        lessonInDraftSection = lessonRepository.save(Lesson.builder()
                .course(largeCourse)
                .section(draftSection)
                .title("Published In Draft Section")
                .slug("published-in-draft-section")
                .content("SECRET_IN_DRAFT_SECTION")
                .sortOrder(1)
                .durationMinutes(8)
                .isPreview(true)
                .status(CourseStatus.PUBLISHED)
                .build());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @Transactional
    @DisplayName("300-lesson course detail returns section summaries only in O(1) queries without loading lesson payloads")
    void largeCourseDetail_boundedQueriesAndContentProtection() {
        SecurityContextHolder.clearContext();

        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);
        stats.clear();

        CourseDetailPublicRes res = coursePublicService.getCourseDetailBySlug(largeCourse.getSlug());

        long queryCount = stats.getPrepareStatementCount();
        // course + sections projection + section counts + firstLessonId
        assertThat(queryCount).isLessThanOrEqualTo(5L);

        assertThat(res.getIsEnrolled()).isFalse();
        assertThat(res.getFirstLessonId()).isNotNull();
        assertThat(res.getSections()).hasSize(20);
        assertThat(res.getSections()).allSatisfy(section -> {
            assertThat(section.getLessonCount()).isEqualTo(15);
            assertThat(section.getLessons()).isEmpty();
        });
    }

    @Test
    @DisplayName("GET /api/v1/courses/{slug}/curriculum paginates with bounded size <= 100 and never exposes LONGTEXT or preview media")
    void paginatedCurriculumEndpoint_boundsPayloadAndEnforcesSecurity() throws Exception {
        // Request oversized page=0,size=500 -> clamped to 100
        mockMvc.perform(get("/api/v1/courses/" + largeCourse.getSlug() + "/curriculum")
                        .param("page", "0")
                        .param("size", "500")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.content", hasSize(100)))
                .andExpect(jsonPath("$.result.totalElements").value(300))
                .andExpect(jsonPath("$.result.totalPages").value(3))
                .andExpect(jsonPath("$.result.content[0].sectionId").isNumber())
                .andExpect(jsonPath("$.result.content[0].isPreview").value(true))
                .andExpect(jsonPath("$.result.content[0].content").doesNotExist())
                .andExpect(jsonPath("$.result.content[0].videoUrl").doesNotExist())
                .andExpect(jsonPath("$.result.content[2].isPreview").value(false))
                .andExpect(jsonPath("$.result.content[2].content").doesNotExist())
                .andExpect(jsonPath("$.result.content[2].videoUrl").doesNotExist());

        // Draft course returns 404
        mockMvc.perform(get("/api/v1/courses/" + draftCourse.getSlug() + "/curriculum")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    @DisplayName("Empty curriculum course returns empty sections, null firstLessonId, and empty curriculum page")
    void emptyCurriculumCourse_returnsEmptySectionsAndEmptyCurriculumPage() throws Exception {
        Course emptyCourse = courseRepository.saveAndFlush(Course.builder()
                .teacher(largeCourse.getTeacher())
                .title("Empty Course")
                .slug("empty-course-" + System.nanoTime())
                .level(CourseLevel.N5)
                .courseType(CourseType.FREE)
                .status(CourseStatus.PUBLISHED)
                .totalLessons(0)
                .totalDurationMinutes(0)
                .build());

        CourseDetailPublicRes res = coursePublicService.getCourseDetailBySlug(emptyCourse.getSlug());
        assertThat(res.getSections()).isEmpty();
        assertThat(res.getFirstLessonId()).isNull();

        mockMvc.perform(get("/api/v1/courses/" + emptyCourse.getSlug() + "/curriculum")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.content", hasSize(0)))
                .andExpect(jsonPath("$.result.totalElements").value(0));
    }

    @Test
    @Transactional
    @DisplayName("Preserves isEnrolled=true for enrolled student on large course")
    void preservesEnrollmentInfoForEnrolledStudent() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(enrolledStudent.getEmail(), "N/A", List.of())
        );

        CourseDetailPublicRes res = coursePublicService.getCourseDetailBySlug(largeCourse.getSlug());
        assertThat(res.getIsEnrolled()).isTrue();
    }
}
