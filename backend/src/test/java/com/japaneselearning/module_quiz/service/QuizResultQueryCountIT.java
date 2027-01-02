package com.japaneselearning.module_quiz.service;

import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_quiz.dto.QuizResultAnswerRes;
import com.japaneselearning.module_quiz.dto.QuizResultRes;
import com.japaneselearning.module_quiz.entity.Answer;
import com.japaneselearning.module_quiz.entity.Question;
import com.japaneselearning.module_quiz.entity.Quiz;
import com.japaneselearning.module_quiz.entity.QuizAttempt;
import com.japaneselearning.module_quiz.entity.QuizAttemptAnswer;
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.jpa.open-in-view=false",
        "spring.task.scheduling.enabled=false"
})
class QuizResultQueryCountIT {

    @Autowired
    private QuizLearningService quizLearningService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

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
    private EntityManagerFactory entityManagerFactory;

    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        student = userRepository.save(User.builder()
                .email("quiz-result-it-" + suffix + "@example.com")
                .passwordHash("encoded")
                .fullName("Quiz Result IT Student")
                .status(UserStatus.ACTIVE)
                .build());

        User teacher = userRepository.save(User.builder()
                .email("quiz-result-teacher-" + suffix + "@example.com")
                .passwordHash("encoded")
                .fullName("Quiz Result IT Teacher")
                .status(UserStatus.ACTIVE)
                .build());

        course = courseRepository.save(Course.builder()
                .title("Quiz Result IT Course " + suffix)
                .slug("quiz-result-it-" + suffix)
                .teacher(teacher)
                .level(CourseLevel.N5)
                .courseType(CourseType.FREE)
                .status(CourseStatus.PUBLISHED)
                .build());

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        student.getEmail(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
                )
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("getAttemptResult executes constant SQL query count regardless of attempt size with open-in-view=false")
    void getAttemptResult_constantQueryCountAsAttemptSizeGrows() {
        SeededAttempt small = seedSubmittedAttempt("Small Quiz", 2);
        SeededAttempt large = seedSubmittedAttempt("Large Quiz", 20);

        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);

        stats.clear();
        QuizResultRes smallResult = quizLearningService.getAttemptResult(small.quizId(), small.attemptId());
        long smallQueries = stats.getPrepareStatementCount();

        stats.clear();
        QuizResultRes largeResult = quizLearningService.getAttemptResult(large.quizId(), large.attemptId());
        long largeQueries = stats.getPrepareStatementCount();

        // Query count must remain strictly constant regardless of 2 vs 20 answers
        assertThat(smallQueries).isPositive().isLessThanOrEqualTo(6);
        assertThat(largeQueries).isEqualTo(smallQueries);

        // Verify exact QuizResultRes contract and deterministic ordering
        assertThat(smallResult.getAnswers()).hasSize(2);
        assertThat(largeResult.getAnswers()).hasSize(20);
        assertThat(largeResult.getQuizId()).isEqualTo(large.quizId());
        assertThat(largeResult.getAttemptId()).isEqualTo(large.attemptId());
        assertThat(largeResult.getStatus()).isEqualTo("SUBMITTED");
        assertThat(largeResult.getPassed()).isTrue();

        for (int i = 0; i < 20; i++) {
            QuizResultAnswerRes ans = largeResult.getAnswers().get(i);
            assertThat(ans.getQuestionId()).isEqualTo(large.questionIds().get(i));
            assertThat(ans.getQuestionContent()).isEqualTo("Question " + (i + 1));
            assertThat(ans.getExplanation()).isEqualTo("Explanation " + (i + 1));
            assertThat(ans.getCorrectAnswerContent()).isEqualTo("Correct " + (i + 1));
            if (i % 2 == 0) {
                assertThat(ans.getQuestionType()).isEqualTo(QuestionType.SINGLE_CHOICE.name());
                assertThat(ans.getSelectedAnswerId()).isNotNull();
                assertThat(ans.getSelectedAnswerIds()).containsExactly(ans.getSelectedAnswerId());
                assertThat(ans.getSelectedAnswerContent()).isEqualTo("Correct " + (i + 1));
            } else {
                assertThat(ans.getQuestionType()).isEqualTo(QuestionType.FILL_BLANK.name());
                assertThat(ans.getSelectedAnswerId()).isNull();
                assertThat(ans.getSelectedAnswerIds()).isNull();
                assertThat(ans.getUserAnswerText()).isEqualTo("Typed " + (i + 1));
                assertThat(ans.getSelectedAnswerContent()).isEqualTo("Typed " + (i + 1));
            }
        }
    }

    private SeededAttempt seedSubmittedAttempt(String title, int questionCount) {
        Quiz quiz = quizRepository.save(Quiz.builder()
                .course(course)
                .title(title)
                .status(QuizStatus.PUBLISHED)
                .passingScore(new BigDecimal("50.00"))
                .build());

        QuizAttempt attempt = attemptRepository.save(QuizAttempt.builder()
                .quiz(quiz)
                .user(student)
                .attemptNumber(1)
                .status(QuizAttemptStatus.SUBMITTED)
                .score(BigDecimal.valueOf(questionCount * 10L))
                .passed(true)
                .startedAt(LocalDateTime.now().minusMinutes(5))
                .submittedAt(LocalDateTime.now())
                .build());

        List<Long> questionIds = new ArrayList<>(questionCount);
        for (int i = 1; i <= questionCount; i++) {
            boolean singleChoice = (i % 2 == 1);
            Question question = questionRepository.save(Question.builder()
                    .quiz(quiz)
                    .content("Question " + i)
                    .questionType(singleChoice ? QuestionType.SINGLE_CHOICE : QuestionType.FILL_BLANK)
                    .points(new BigDecimal("10.00"))
                    .sortOrder(i)
                    .explanation("Explanation " + i)
                    .build());
            questionIds.add(question.getId());

            Answer correct = answerRepository.save(Answer.builder()
                    .question(question)
                    .content("Correct " + i)
                    .isCorrect(true)
                    .sortOrder(1)
                    .build());
            answerRepository.save(Answer.builder()
                    .question(question)
                    .content("Wrong " + i)
                    .isCorrect(false)
                    .sortOrder(2)
                    .build());

            attemptAnswerRepository.save(QuizAttemptAnswer.builder()
                    .attempt(attempt)
                    .question(question)
                    .answer(singleChoice ? correct : null)
                    .userAnswerText(singleChoice ? null : "Typed " + i)
                    .isCorrect(true)
                    .pointsEarned(new BigDecimal("10.00"))
                    .build());
        }

        return new SeededAttempt(quiz.getId(), attempt.getId(), questionIds);
    }

    private record SeededAttempt(Long quizId, Long attemptId, List<Long> questionIds) {
    }
}
