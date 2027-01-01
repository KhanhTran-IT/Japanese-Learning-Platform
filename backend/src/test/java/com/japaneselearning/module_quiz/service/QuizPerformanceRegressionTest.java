package com.japaneselearning.module_quiz.service;

import com.japaneselearning.common.observability.ObservabilityMetrics;
import com.japaneselearning.common.response.PageResponse;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.entity.CourseSection;
import com.japaneselearning.module_course.entity.Lesson;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.repository.LessonRepository;
import com.japaneselearning.module_enrollment.entity.CourseEnrollment;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_leaderboard.service.ScoringService;
import com.japaneselearning.module_quiz.dto.QuizDiscoveryRes;
import com.japaneselearning.module_quiz.dto.QuizAttemptSummaryRes;
import com.japaneselearning.module_quiz.entity.Quiz;
import com.japaneselearning.module_quiz.entity.QuizAttempt;
import com.japaneselearning.module_quiz.enums.QuizAttemptStatus;
import com.japaneselearning.module_quiz.enums.QuizStatus;
import com.japaneselearning.module_quiz.repository.AnswerRepository;
import com.japaneselearning.module_quiz.repository.QuestionRepository;
import com.japaneselearning.module_quiz.repository.QuizAttemptAnswerRepository;
import com.japaneselearning.module_quiz.repository.QuizAttemptRepository;
import com.japaneselearning.module_quiz.repository.QuizRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuizPerformanceRegressionTest {

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private AnswerRepository answerRepository;

    @Mock
    private QuizAttemptRepository attemptRepository;

    @Mock
    private QuizAttemptAnswerRepository attemptAnswerRepository;

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private ScoringService scoringService;

    @Mock
    private ObservabilityMetrics observabilityMetrics;

    @InjectMocks
    private QuizLearningServiceImpl quizLearningService;

    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        student = User.builder()
                .id(1L)
                .email("student@test.com")
                .fullName("Test Student")
                .build();

        course = Course.builder()
                .id(10L)
                .title("N5 Japanese")
                .status(CourseStatus.PUBLISHED)
                .build();

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("student@test.com");
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        when(userRepository.findByEmail("student@test.com")).thenReturn(Optional.of(student));

        CourseSection section = CourseSection.builder()
                .id(1L)
                .status(CourseStatus.PUBLISHED)
                .build();

        Lesson lesson = Lesson.builder()
                .id(20L)
                .course(course)
                .section(section)
                .status(CourseStatus.PUBLISHED)
                .build();

        lenient().when(lessonRepository.findById(any())).thenReturn(Optional.of(lesson));
        lenient().when(enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("getMyAttempts should load attempts and map quiz info eagerly without individual quiz lookups")
    void getMyAttempts_shouldMapAttemptsEagerly() {
        Quiz quiz = Quiz.builder()
                .id(100L)
                .title("Kanji Quiz 1")
                .passingScore(BigDecimal.valueOf(80.0))
                .build();

        QuizAttempt attempt = QuizAttempt.builder()
                .id(501L)
                .user(student)
                .quiz(quiz)
                .score(BigDecimal.valueOf(90.0))
                .totalQuestions(10)
                .correctCount(9)
                .passed(true)
                .status(QuizAttemptStatus.SUBMITTED)
                .startedAt(LocalDateTime.now().minusHours(1))
                .submittedAt(LocalDateTime.now())
                .build();

        when(attemptRepository.findByUserId(eq(student.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(attempt)));

        PageResponse<QuizAttemptSummaryRes> result = quizLearningService.getMyAttempts();

        assertThat(result.getData()).hasSize(1);
        assertThat(result.getData().get(0).getQuizTitle()).isEqualTo("Kanji Quiz 1");
        assertThat(result.getData().get(0).getPassingScore()).isEqualByComparingTo(BigDecimal.valueOf(80.0));
        assertThat(result.getData().get(0).getPassed()).isTrue();

        verify(attemptRepository, times(1)).findByUserId(eq(student.getId()), any(Pageable.class));
        // Verify no individual findById calls for quizzes
        verifyNoInteractions(quizRepository);
    }

    @Test
    @DisplayName("getLessonQuizzes should use batch queries instead of N+1 per-quiz queries")
    void getLessonQuizzes_shouldUseBatchQueries_avoidingNPlusOne() {
        Long lessonId = 20L;

        Quiz quiz1 = Quiz.builder()
                .id(101L)
                .course(course)
                .title("Quiz 1")
                .status(QuizStatus.PUBLISHED)
                .maxAttempts(3)
                .passingScore(BigDecimal.valueOf(70.0))
                .build();

        Quiz quiz2 = Quiz.builder()
                .id(102L)
                .course(course)
                .title("Quiz 2")
                .status(QuizStatus.PUBLISHED)
                .maxAttempts(2)
                .passingScore(BigDecimal.valueOf(80.0))
                .build();

        when(quizRepository.findByLessonIdAndStatus(lessonId, QuizStatus.PUBLISHED))
                .thenReturn(List.of(quiz1, quiz2));

        when(enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(eq(student.getId()), eq(course.getId()), any()))
                .thenReturn(true);

        List<Long> expectedQuizIds = List.of(101L, 102L);

        // Batch question counts
        List<Object[]> questionCounts = List.of(
                new Object[]{101L, 5L},
                new Object[]{102L, 10L}
        );
        when(questionRepository.countQuestionsByQuizIds(expectedQuizIds))
                .thenReturn(questionCounts);

        // Batch attempt counts
        List<Object[]> attemptCounts = List.of(
                new Object[]{101L, 1L},
                new Object[]{102L, 2L}
        );
        when(attemptRepository.countAttemptsByUserIdAndQuizIds(student.getId(), expectedQuizIds))
                .thenReturn(attemptCounts);

        // Batch latest attempts (database-side 1-row-per-quiz projection)
        QuizAttemptRepository.LatestQuizAttemptProjection latestQ1 =
                mock(QuizAttemptRepository.LatestQuizAttemptProjection.class);
        when(latestQ1.getQuizId()).thenReturn(101L);
        when(latestQ1.getAttemptId()).thenReturn(601L);
        when(latestQ1.getStatus()).thenReturn(QuizAttemptStatus.SUBMITTED);
        when(latestQ1.getScore()).thenReturn(BigDecimal.valueOf(85.0));
        when(latestQ1.getPassed()).thenReturn(true);

        when(attemptRepository.findLatestAttemptsByUserIdAndQuizIds(student.getId(), expectedQuizIds))
                .thenReturn(List.of(latestQ1));

        List<QuizDiscoveryRes> result = quizLearningService.getLessonQuizzes(lessonId);

        assertThat(result).hasSize(2);
        verify(attemptRepository, never()).findByUserIdAndQuizIdInOrderByStartedAtDesc(any(), any());

        // Quiz 1 assertions
        QuizDiscoveryRes res1 = result.stream().filter(r -> r.getId().equals(101L)).findFirst().orElseThrow();
        assertThat(res1.getQuestionCount()).isEqualTo(5);
        assertThat(res1.getRemainingAttempts()).isEqualTo(2); // 3 max - 1 used
        assertThat(res1.getLatestAttemptId()).isEqualTo(601L);
        assertThat(res1.getLatestScore()).isEqualByComparingTo(BigDecimal.valueOf(85.0));

        // Quiz 2 assertions
        QuizDiscoveryRes res2 = result.stream().filter(r -> r.getId().equals(102L)).findFirst().orElseThrow();
        assertThat(res2.getQuestionCount()).isEqualTo(10);
        assertThat(res2.getRemainingAttempts()).isEqualTo(0); // 2 max - 2 used
        assertThat(res2.getLatestAttemptId()).isNull();

        // Critical regression check: batch methods called exactly ONCE each, NOT in a loop
        verify(questionRepository, times(1)).countQuestionsByQuizIds(expectedQuizIds);
        verify(attemptRepository, times(1)).countAttemptsByUserIdAndQuizIds(student.getId(), expectedQuizIds);
        verify(attemptRepository, times(1)).findLatestAttemptsByUserIdAndQuizIds(student.getId(), expectedQuizIds);

        // Verify per-quiz non-batch methods were NEVER invoked
        verify(questionRepository, never()).countByQuizId(any());
        verify(attemptRepository, never()).countByUserIdAndQuizId(any(), any());
        verify(attemptRepository, never()).findFirstByUserIdAndQuizIdOrderByStartedAtDesc(any(), any());
    }

    @Test
    @DisplayName("getLessonQuizzes should check access once per request regardless of quiz count (constant DB queries)")
    void getLessonQuizzes_checksAccessOncePerRequest_constantQueriesForManyQuizzes() {
        Long lessonId = 20L;
        int quizCount = 25;
        List<Quiz> manyQuizzes = new ArrayList<>();
        List<Long> expectedQuizIds = new ArrayList<>();
        for (int i = 1; i <= quizCount; i++) {
            long qId = 1000L + i;
            expectedQuizIds.add(qId);
            manyQuizzes.add(Quiz.builder()
                    .id(qId)
                    .course(course)
                    .title("Quiz " + i)
                    .status(QuizStatus.PUBLISHED)
                    .maxAttempts(3)
                    .passingScore(BigDecimal.valueOf(70.0))
                    .build());
        }

        when(quizRepository.findByLessonIdAndStatus(lessonId, QuizStatus.PUBLISHED))
                .thenReturn(manyQuizzes);
        when(enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(eq(student.getId()), eq(course.getId()), any()))
                .thenReturn(true);
        when(questionRepository.countQuestionsByQuizIds(expectedQuizIds)).thenReturn(List.of());
        when(attemptRepository.countAttemptsByUserIdAndQuizIds(student.getId(), expectedQuizIds)).thenReturn(List.of());
        when(attemptRepository.findLatestAttemptsByUserIdAndQuizIds(student.getId(), expectedQuizIds)).thenReturn(List.of());

        List<QuizDiscoveryRes> result = quizLearningService.getLessonQuizzes(lessonId);

        assertThat(result).hasSize(quizCount);

        // Access & user lookup must happen ONCE per request, never scaling with quizCount
        verify(userRepository, times(1)).findByEmail("student@test.com");
        verify(lessonRepository, times(1)).findById(lessonId);
        verify(enrollmentRepository, times(1))
                .existsByUserIdAndCourseIdAndStatusIn(eq(student.getId()), eq(course.getId()), any());
        verify(quizRepository, times(1)).findByLessonIdAndStatus(lessonId, QuizStatus.PUBLISHED);
        verify(questionRepository, times(1)).countQuestionsByQuizIds(expectedQuizIds);
        verify(attemptRepository, times(1)).countAttemptsByUserIdAndQuizIds(student.getId(), expectedQuizIds);
        verify(attemptRepository, times(1)).findLatestAttemptsByUserIdAndQuizIds(student.getId(), expectedQuizIds);

        verifyNoMoreInteractions(
                userRepository,
                lessonRepository,
                enrollmentRepository,
                quizRepository,
                questionRepository,
                attemptRepository
        );
    }

    @Test
    @DisplayName("getLessonQuizzes should return empty when no published quizzes exist")
    void getLessonQuizzes_shouldReturnEmptyWhenNoQuizzes() {
        Long lessonId = 30L;
        when(quizRepository.findByLessonIdAndStatus(lessonId, QuizStatus.PUBLISHED))
                .thenReturn(List.of());

        List<QuizDiscoveryRes> result = quizLearningService.getLessonQuizzes(lessonId);

        assertThat(result).isEmpty();
        verifyNoInteractions(questionRepository);
        verifyNoInteractions(attemptRepository);
    }
}
