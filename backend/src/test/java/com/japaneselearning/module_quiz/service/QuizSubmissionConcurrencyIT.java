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
import com.japaneselearning.module_leaderboard.repository.LearningActivityRepository;
import com.japaneselearning.module_leaderboard.repository.UserScoreRepository;
import com.japaneselearning.module_quiz.dto.QuizAttemptStartRes;
import com.japaneselearning.module_quiz.dto.QuizResultRes;
import com.japaneselearning.module_quiz.dto.QuizSubmitAnswerReq;
import com.japaneselearning.module_quiz.dto.QuizSubmitReq;
import com.japaneselearning.module_quiz.entity.Answer;
import com.japaneselearning.module_quiz.entity.Question;
import com.japaneselearning.module_quiz.entity.Quiz;
import com.japaneselearning.module_quiz.entity.QuizAttempt;
import com.japaneselearning.module_quiz.enums.QuestionType;
import com.japaneselearning.module_quiz.enums.QuizAttemptStatus;
import com.japaneselearning.module_quiz.enums.QuizStatus;
import com.japaneselearning.module_quiz.repository.AnswerRepository;
import com.japaneselearning.module_quiz.repository.QuestionRepository;
import com.japaneselearning.module_quiz.repository.QuizAttemptAnswerRepository;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class QuizSubmissionConcurrencyIT {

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
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @Autowired
    private QuizAttemptRepository attemptRepository;

    @Autowired
    private QuizAttemptAnswerRepository attemptAnswerRepository;

    @Autowired
    private LearningActivityRepository learningActivityRepository;

    @Autowired
    private UserScoreRepository userScoreRepository;

    private User student;
    private User otherStudent;
    private Quiz quiz;
    private Quiz otherQuiz;
    private Question question1;
    private Answer q1Correct;
    private Answer q1Wrong;

    @BeforeEach
    void setUp() {
        cleanupData();

        student = userRepository.saveAndFlush(User.builder()
                .email("quiz.submit.student@example.com")
                .passwordHash("password")
                .fullName("Submit Student")
                .status(UserStatus.ACTIVE)
                .build());

        otherStudent = userRepository.saveAndFlush(User.builder()
                .email("quiz.submit.other@example.com")
                .passwordHash("password")
                .fullName("Other Student")
                .status(UserStatus.ACTIVE)
                .build());

        User teacher = userRepository.saveAndFlush(User.builder()
                .email("quiz.submit.teacher@example.com")
                .passwordHash("password")
                .fullName("Submit Teacher")
                .status(UserStatus.ACTIVE)
                .build());

        Course course = courseRepository.saveAndFlush(Course.builder()
                .title("Quiz Submission Concurrency Course")
                .slug("quiz-submit-concurrency-course")
                .teacher(teacher)
                .level(CourseLevel.N5)
                .courseType(CourseType.FREE)
                .status(CourseStatus.PUBLISHED)
                .build());

        enrollmentRepository.saveAndFlush(CourseEnrollment.builder()
                .user(student)
                .course(course)
                .status(EnrollmentStatus.ACTIVE)
                .build());

        enrollmentRepository.saveAndFlush(CourseEnrollment.builder()
                .user(otherStudent)
                .course(course)
                .status(EnrollmentStatus.ACTIVE)
                .build());

        quiz = quizRepository.saveAndFlush(Quiz.builder()
                .course(course)
                .title("Submission Concurrency Quiz")
                .status(QuizStatus.PUBLISHED)
                .passingScore(new BigDecimal("1.00"))
                .maxAttempts(5)
                .timeLimitMinutes(15)
                .build());

        otherQuiz = quizRepository.saveAndFlush(Quiz.builder()
                .course(course)
                .title("Other Quiz")
                .status(QuizStatus.PUBLISHED)
                .passingScore(new BigDecimal("1.00"))
                .maxAttempts(5)
                .build());

        question1 = questionRepository.saveAndFlush(Question.builder()
                .quiz(quiz)
                .content("What is あ?")
                .questionType(QuestionType.SINGLE_CHOICE)
                .points(new BigDecimal("2.00"))
                .sortOrder(1)
                .build());

        q1Correct = answerRepository.saveAndFlush(Answer.builder()
                .question(question1)
                .content("a")
                .isCorrect(true)
                .sortOrder(1)
                .build());

        q1Wrong = answerRepository.saveAndFlush(Answer.builder()
                .question(question1)
                .content("i")
                .isCorrect(false)
                .sortOrder(2)
                .build());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        cleanupData();
    }

    private void cleanupData() {
        attemptAnswerRepository.deleteAll();
        attemptRepository.deleteAll();
        answerRepository.deleteAll();
        questionRepository.deleteAll();
        quizRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        learningActivityRepository.deleteAll();
        userScoreRepository.deleteAll();
        userRepository.deleteAll();
    }

    private void authenticateAs(User user) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                user.getEmail(), null, Collections.emptyList()));
        SecurityContextHolder.setContext(context);
    }

    @Test
    @DisplayName("Concurrent submissions: only one request creates QuizAttemptAnswer rows and awards XP; all return identical result")
    void concurrentSubmissions_onlyOneFinalizesAndCreatesAnswers_allReturnIdenticalResult() throws Exception {
        authenticateAs(student);
        QuizAttemptStartRes started = quizLearningService.startAttempt(quiz.getId());
        SecurityContextHolder.clearContext();

        QuizSubmitReq req = new QuizSubmitReq();
        req.setAttemptId(started.getAttemptId());
        req.setAnswers(List.of(QuizSubmitAnswerReq.builder()
                .questionId(question1.getId())
                .answerId(q1Correct.getId())
                .build()));

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch fire = new CountDownLatch(1);
        List<Future<QuizResultRes>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    authenticateAs(student);
                    ready.countDown();
                    fire.await(5, TimeUnit.SECONDS);
                    try {
                        return quizLearningService.submitAttempt(quiz.getId(), req);
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                }));
            }

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            fire.countDown();

            List<QuizResultRes> results = new ArrayList<>();
            for (Future<QuizResultRes> future : futures) {
                results.add(future.get(15, TimeUnit.SECONDS));
            }

            QuizResultRes first = results.get(0);
            assertThat(first.getAttemptId()).isEqualTo(started.getAttemptId());
            assertThat(first.getStatus()).isEqualTo("SUBMITTED");
            assertThat(first.getPassed()).isTrue();
            assertThat(first.getScore()).isEqualByComparingTo("2.00");

            assertThat(results).allSatisfy(res -> {
                assertThat(res.getAttemptId()).isEqualTo(first.getAttemptId());
                assertThat(res.getStatus()).isEqualTo("SUBMITTED");
                assertThat(res.getScore()).isEqualByComparingTo(first.getScore());
                assertThat(res.getSubmittedAt().truncatedTo(ChronoUnit.MILLIS))
                        .isEqualTo(first.getSubmittedAt().truncatedTo(ChronoUnit.MILLIS));
                assertThat(res.getAnswers()).hasSize(1);
            });

            // Only 1 QuizAttemptAnswer record created (no duplicates)
            assertThat(attemptAnswerRepository.findByAttemptId(started.getAttemptId())).hasSize(1);

            // XP awarded exactly once
            assertThat(learningActivityRepository.findByUserIdAndActivityTypeAndReferenceId(
                    student.getId(), "QUIZ_PASSED", quiz.getId())).isPresent();
            assertThat(userScoreRepository.findByUserIdAndPeriodTypeAndPeriodValue(
                    student.getId(), "ALL_TIME", "ALL"))
                    .isPresent()
                    .get()
                    .satisfies(score -> assertThat(score.getTotalXp()).isEqualTo(200));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("Network retry: resubmitting a completed attempt is idempotent and preserves original score and XP")
    void networkRetry_afterCompletedSubmission_isIdempotentAndPreservesOriginalResultAndXp() {
        authenticateAs(student);
        QuizAttemptStartRes started = quizLearningService.startAttempt(quiz.getId());

        QuizSubmitReq initialReq = new QuizSubmitReq();
        initialReq.setAttemptId(started.getAttemptId());
        initialReq.setAnswers(List.of(QuizSubmitAnswerReq.builder()
                .questionId(question1.getId())
                .answerId(q1Correct.getId())
                .build()));

        QuizResultRes initialRes = quizLearningService.submitAttempt(quiz.getId(), initialReq);

        // Retry with different payload (simulating duplicate/stale client retry)
        QuizSubmitReq retryReq = new QuizSubmitReq();
        retryReq.setAttemptId(started.getAttemptId());
        retryReq.setAnswers(List.of(QuizSubmitAnswerReq.builder()
                .questionId(question1.getId())
                .answerId(q1Wrong.getId())
                .build()));

        QuizResultRes retryRes = quizLearningService.submitAttempt(quiz.getId(), retryReq);

        assertThat(retryRes.getAttemptId()).isEqualTo(initialRes.getAttemptId());
        assertThat(retryRes.getStatus()).isEqualTo("SUBMITTED");
        assertThat(retryRes.getScore()).isEqualByComparingTo("2.00");
        assertThat(retryRes.getPassed()).isTrue();
        assertThat(retryRes.getSubmittedAt().truncatedTo(ChronoUnit.MILLIS))
                .isEqualTo(initialRes.getSubmittedAt().truncatedTo(ChronoUnit.MILLIS));
        assertThat(attemptAnswerRepository.findByAttemptId(started.getAttemptId())).hasSize(1);
    }

    @Test
    @DisplayName("Security on retry: completed attempt still enforces ownership and quiz matching")
    void retryOnCompletedAttempt_stillEnforcesOwnershipAndQuizMatching() {
        authenticateAs(student);
        QuizAttemptStartRes started = quizLearningService.startAttempt(quiz.getId());

        QuizSubmitReq req = new QuizSubmitReq();
        req.setAttemptId(started.getAttemptId());
        req.setAnswers(List.of(QuizSubmitAnswerReq.builder()
                .questionId(question1.getId())
                .answerId(q1Correct.getId())
                .build()));
        quizLearningService.submitAttempt(quiz.getId(), req);

        // Wrong quizId by owner
        assertThatThrownBy(() -> quizLearningService.submitAttempt(otherQuiz.getId(), req))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REQUEST);

        // Another user trying to submit owner's completed attempt
        authenticateAs(otherStudent);
        assertThatThrownBy(() -> quizLearningService.submitAttempt(quiz.getId(), req))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.QUIZ_ATTEMPT_FORBIDDEN);
    }

    @Test
    @DisplayName("Expired attempt: EXPIRED status is rejected without creating answers")
    void expiredAttempt_isRejectedEvenOnRetry() {
        QuizAttempt expiredAttempt = attemptRepository.saveAndFlush(QuizAttempt.builder()
                .user(student)
                .quiz(quiz)
                .attemptNumber(1)
                .startedAt(LocalDateTime.now(ZoneOffset.UTC).minusMinutes(30))
                .expiresAt(LocalDateTime.now(ZoneOffset.UTC).minusMinutes(15))
                .status(QuizAttemptStatus.EXPIRED)
                .build());

        authenticateAs(student);
        QuizSubmitReq req = new QuizSubmitReq();
        req.setAttemptId(expiredAttempt.getId());
        req.setAnswers(List.of(QuizSubmitAnswerReq.builder()
                .questionId(question1.getId())
                .answerId(q1Correct.getId())
                .build()));

        assertThatThrownBy(() -> quizLearningService.submitAttempt(quiz.getId(), req))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.QUIZ_ATTEMPT_EXPIRED);

        assertThat(attemptAnswerRepository.findByAttemptId(expiredAttempt.getId())).isEmpty();
    }
}
