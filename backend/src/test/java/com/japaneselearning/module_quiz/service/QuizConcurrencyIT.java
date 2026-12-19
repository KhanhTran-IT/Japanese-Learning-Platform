package com.japaneselearning.module_quiz.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_enrollment.entity.CourseEnrollment;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_quiz.dto.QuizAttemptStartRes;
import com.japaneselearning.module_quiz.entity.Quiz;
import com.japaneselearning.module_quiz.entity.QuizAttempt;
import com.japaneselearning.module_quiz.enums.QuizStatus;
import com.japaneselearning.module_quiz.repository.QuizAttemptRepository;
import com.japaneselearning.module_quiz.repository.QuizRepository;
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
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
public class QuizConcurrencyIT {

    @Autowired
    private QuizLearningService quizLearningService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseEnrollmentRepository enrollmentRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuizAttemptRepository attemptRepository;

    private User testUser;
    private Quiz testQuiz;

    @BeforeEach
    void setUp() {
        // Clean up before starting
        attemptRepository.deleteAll();
        quizRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();

        // 1. Create a user (student)
        testUser = User.builder()
                .email("concurrency.test@example.com")
                .passwordHash("password")
                .fullName("Concurrency Test User")
                .status(UserStatus.ACTIVE)
                .build();
        testUser = userRepository.saveAndFlush(testUser);

        // 1b. Create a teacher
        User teacher = User.builder()
                .email("teacher.test@example.com")
                .passwordHash("password")
                .fullName("Concurrency Teacher")
                .status(UserStatus.ACTIVE)
                .build();
        teacher = userRepository.saveAndFlush(teacher);

        // 2. Create a course
        Course course = Course.builder()
                .title("Test Course")
                .slug("test-course")
                .teacher(teacher)
                .level(CourseLevel.N5)
                .courseType(CourseType.FREE)
                .status(CourseStatus.PUBLISHED)
                .build();
        course = courseRepository.saveAndFlush(course);

        // 3. Enroll the user
        CourseEnrollment enrollment = CourseEnrollment.builder()
                .user(testUser)
                .course(course)
                .status(EnrollmentStatus.ACTIVE)
                .build();
        enrollmentRepository.saveAndFlush(enrollment);

        // 4. Create a published quiz with maxAttempts = 2
        testQuiz = Quiz.builder()
                .course(course)
                .title("Concurrency Test Quiz")
                .status(QuizStatus.PUBLISHED)
                .maxAttempts(2)
                .build();
        testQuiz = quizRepository.saveAndFlush(testQuiz);
    }

    @AfterEach
    void tearDown() {
        attemptRepository.deleteAll();
        quizRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void startAttempt_ShouldNotExceedMaxAttempts_UnderHighConcurrency() throws InterruptedException {
        int numberOfThreads = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger exceptionCount = new AtomicInteger();

        for (int i = 0; i < numberOfThreads; i++) {
            executorService.execute(() -> {
                try {
                    // Set up security context for this thread
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            testUser.getEmail(), null, Collections.emptyList());
                    context.setAuthentication(auth);
                    SecurityContextHolder.setContext(context);

                    // Wait for all threads to be ready
                    startLatch.await();

                    // Try to start attempt
                    quizLearningService.startAttempt(testQuiz.getId());
                    successCount.incrementAndGet();
                } catch (AppException e) {
                    if (e.getErrorCode() == ErrorCode.QUIZ_MAX_ATTEMPTS_REACHED) {
                        exceptionCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // If DataIntegrityViolationException is somehow not mapped (it shouldn't be if we mapped it)
                    // We can also count it.
                    e.printStackTrace();
                } finally {
                    SecurityContextHolder.clearContext();
                    latch.countDown();
                }
            });
        }

        // Fire all threads at once
        startLatch.countDown();
        // Wait for all threads to finish
        latch.await();
        executorService.shutdown();

        // Atomic REQUIRES_NEW retry-after-duplicate guarantees exact slot allocation up to maxAttempts = 2
        int successes = successCount.get();
        assertEquals(2, successes, "Exactly 2 attempts should succeed for maxAttempts=2");
        assertEquals(numberOfThreads - 2, exceptionCount.get(), "Remaining 8 attempts should fail with QUIZ_MAX_ATTEMPTS_REACHED");

        // Verify database has exact count and sequential unique attempt numbers [1, 2]
        List<QuizAttempt> persisted = attemptRepository.findByUserIdAndQuizId(testUser.getId(), testQuiz.getId());
        assertThat(persisted).hasSize(2);
        assertThat(persisted).extracting(QuizAttempt::getAttemptNumber).containsExactlyInAnyOrder(1, 2);
    }

    @Test
    @DisplayName("Concurrent unlimited attempts: all 10 threads succeed with unique sequential attempt numbers 1..10")
    void startAttempt_UnlimitedAttempts_AllSucceedWithUniqueSequentialNumbers() throws InterruptedException {
        testQuiz.setMaxAttempts(null);
        testQuiz = quizRepository.saveAndFlush(testQuiz);

        int numberOfThreads = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);

        Set<Long> createdAttemptIds = ConcurrentHashMap.newKeySet();
        AtomicInteger unexpectedErrors = new AtomicInteger();

        for (int i = 0; i < numberOfThreads; i++) {
            executorService.execute(() -> {
                try {
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(new UsernamePasswordAuthenticationToken(
                            testUser.getEmail(), null, Collections.emptyList()));
                    SecurityContextHolder.setContext(context);

                    startLatch.await();

                    QuizAttemptStartRes res = quizLearningService.startAttempt(testQuiz.getId());
                    createdAttemptIds.add(res.getAttemptId());
                } catch (Exception e) {
                    unexpectedErrors.incrementAndGet();
                    e.printStackTrace();
                } finally {
                    SecurityContextHolder.clearContext();
                    latch.countDown();
                }
            });
        }

        startLatch.countDown();
        latch.await();
        executorService.shutdown();

        assertEquals(0, unexpectedErrors.get(), "No thread should fail on unlimited quiz");
        assertEquals(numberOfThreads, createdAttemptIds.size(), "All 10 threads should get distinct attempt IDs");

        List<QuizAttempt> persisted = attemptRepository.findByUserIdAndQuizId(testUser.getId(), testQuiz.getId());
        assertThat(persisted).hasSize(numberOfThreads);
        Set<Integer> attemptNumbers = persisted.stream().map(QuizAttempt::getAttemptNumber).collect(Collectors.toSet());
        assertThat(attemptNumbers).containsExactlyInAnyOrder(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
    }

    @Test
    @DisplayName("Genuine maxAttempts rejection: sequential call after reaching maxAttempts=2 throws QUIZ_MAX_ATTEMPTS_REACHED")
    void startAttempt_GenuineMaxAttemptsReached_RejectsWithoutInserting() {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                testUser.getEmail(), null, Collections.emptyList()));
        SecurityContextHolder.setContext(context);

        try {
            QuizAttemptStartRes first = quizLearningService.startAttempt(testQuiz.getId());
            QuizAttemptStartRes second = quizLearningService.startAttempt(testQuiz.getId());

            assertThat(first.getRemainingAttempts()).isEqualTo(1L);
            assertThat(second.getRemainingAttempts()).isEqualTo(0L);

            assertThatThrownBy(() -> quizLearningService.startAttempt(testQuiz.getId()))
                    .isInstanceOf(AppException.class)
                    .hasFieldOrPropertyWithValue("errorCode", ErrorCode.QUIZ_MAX_ATTEMPTS_REACHED);

            assertThat(attemptRepository.countByUserIdAndQuizId(testUser.getId(), testQuiz.getId())).isEqualTo(2L);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
