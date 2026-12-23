package com.japaneselearning.module_admin.service;

import com.japaneselearning.module_admin.dto.AdminDashboardRes;
import com.japaneselearning.module_admin.dto.RecentCourseRes;
import com.japaneselearning.module_admin.dto.RecentUserRes;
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
import com.japaneselearning.module_user.entity.Role;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.enums.RoleName;
import com.japaneselearning.module_user.enums.UserStatus;
import com.japaneselearning.module_user.repository.RoleRepository;
import com.japaneselearning.module_user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
class AdminDashboardServiceIT {

    @Autowired
    private AdminDashboardService adminDashboardService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseSectionRepository courseSectionRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private CourseEnrollmentRepository courseEnrollmentRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    @DisplayName("getDashboardStats returns exact counts, deterministic createdAt DESC + id DESC ordering, and <= 4 SQL queries")
    void getDashboardStats_deterministicOrderingAndBoundedQueries() {
        Role studentRole = roleRepository.findByName(RoleName.STUDENT)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.STUDENT).build()));
        Role teacherRole = roleRepository.findByName(RoleName.TEACHER)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.TEACHER).build()));

        LocalDateTime olderTime = LocalDateTime.of(2026, 12, 20, 10, 0, 0);
        LocalDateTime tiedNewestTime = LocalDateTime.of(2026, 12, 22, 8, 0, 0);

        User teacher = userRepository.save(User.builder()
                .email("dash_teacher@example.com")
                .fullName("Dash Teacher")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .roles(new HashSet<>(Set.of(teacherRole)))
                .build());
        teacher.setCreatedAt(olderTime);
        userRepository.save(teacher);

        // Seed 6 students, with 3 sharing the exact same newest createdAt timestamp
        User[] newestUsers = new User[3];
        for (int i = 0; i < 3; i++) {
            User u = userRepository.save(User.builder()
                    .email("dash_old_" + i + "@example.com")
                    .fullName("Old User " + i)
                    .passwordHash("hashed")
                    .status(UserStatus.ACTIVE)
                    .roles(new HashSet<>(Set.of(studentRole)))
                    .build());
            u.setCreatedAt(olderTime.plusMinutes(i));
            userRepository.save(u);
        }
        for (int i = 0; i < 3; i++) {
            User u = userRepository.save(User.builder()
                    .email("dash_tied_" + i + "@example.com")
                    .fullName("Tied User " + i)
                    .passwordHash("hashed")
                    .status(UserStatus.ACTIVE)
                    .roles(new HashSet<>(Set.of(studentRole)))
                    .build());
            u.setCreatedAt(tiedNewestTime);
            newestUsers[i] = userRepository.save(u);
        }

        // Seed 6 courses, with 3 sharing the exact same newest createdAt timestamp
        Course[] newestCourses = new Course[3];
        for (int i = 0; i < 3; i++) {
            Course c = courseRepository.save(Course.builder()
                    .teacher(teacher)
                    .title("Old Course " + i)
                    .slug("dash-old-course-" + i)
                    .level(CourseLevel.N5)
                    .courseType(CourseType.FREE)
                    .originalPrice(BigDecimal.ZERO)
                    .status(CourseStatus.PUBLISHED)
                    .build());
            c.setCreatedAt(olderTime.plusMinutes(i));
            courseRepository.save(c);
        }
        for (int i = 0; i < 3; i++) {
            Course c = courseRepository.save(Course.builder()
                    .teacher(teacher)
                    .title("Tied Course " + i)
                    .slug("dash-tied-course-" + i)
                    .level(CourseLevel.N4)
                    .courseType(CourseType.PAID)
                    .originalPrice(BigDecimal.valueOf(300000))
                    .status(CourseStatus.DRAFT)
                    .build());
            c.setCreatedAt(tiedNewestTime);
            newestCourses[i] = courseRepository.save(c);
        }

        CourseSection section = courseSectionRepository.save(CourseSection.builder()
                .course(newestCourses[0])
                .title("Section 1")
                .sortOrder(1)
                .build());
        lessonRepository.save(Lesson.builder()
                .course(newestCourses[0])
                .section(section)
                .title("Lesson 1")
                .slug("dash-lesson-1")
                .sortOrder(1)
                .build());
        courseEnrollmentRepository.save(CourseEnrollment.builder()
                .user(newestUsers[0])
                .course(newestCourses[0])
                .status(EnrollmentStatus.ACTIVE)
                .build());

        entityManager.flush();
        entityManager.clear();

        long expectedUsers = userRepository.count();
        long expectedCourses = courseRepository.count();
        long expectedLessons = lessonRepository.count();
        long expectedEnrollments = courseEnrollmentRepository.count();

        entityManager.clear();

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        AdminDashboardRes result = adminDashboardService.getDashboardStats();

        long preparedStatements = statistics.getPrepareStatementCount();
        assertThat(preparedStatements).isBetween(1L, 4L);

        assertThat(result.getTotalUsers()).isEqualTo(expectedUsers);
        assertThat(result.getTotalCourses()).isEqualTo(expectedCourses);
        assertThat(result.getTotalLessons()).isEqualTo(expectedLessons);
        assertThat(result.getTotalEnrollments()).isEqualTo(expectedEnrollments);

        // Top 3 recent users must be the 3 tied newest users ordered by id DESC
        assertThat(result.getRecentUsers()).hasSize(5);
        List<Long> top3UserIds = result.getRecentUsers().subList(0, 3).stream()
                .map(RecentUserRes::getId)
                .toList();
        assertThat(top3UserIds).containsExactly(
                newestUsers[2].getId(),
                newestUsers[1].getId(),
                newestUsers[0].getId()
        );
        assertThat(result.getRecentUsers().get(0).getRole()).isEqualTo("STUDENT");

        // Top 3 recent courses must be the 3 tied newest courses ordered by id DESC
        assertThat(result.getRecentCourses()).hasSize(5);
        List<Long> top3CourseIds = result.getRecentCourses().subList(0, 3).stream()
                .map(RecentCourseRes::getId)
                .toList();
        assertThat(top3CourseIds).containsExactly(
                newestCourses[2].getId(),
                newestCourses[1].getId(),
                newestCourses[0].getId()
        );
        assertThat(result.getRecentCourses().get(0).getTeacherName()).isEqualTo("Dash Teacher");
    }
}
