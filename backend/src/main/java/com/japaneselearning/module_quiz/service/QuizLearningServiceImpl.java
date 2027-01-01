package com.japaneselearning.module_quiz.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.common.observability.ObservabilityMetrics;
import com.japaneselearning.common.response.PageResponse;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.entity.Lesson;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.repository.LessonRepository;
import com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import com.japaneselearning.module_quiz.dto.*;
import com.japaneselearning.module_quiz.entity.*;
import com.japaneselearning.module_quiz.enums.QuestionType;
import com.japaneselearning.module_quiz.enums.QuizAttemptStatus;
import com.japaneselearning.module_quiz.enums.QuizStatus;
import com.japaneselearning.module_quiz.repository.*;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import com.japaneselearning.module_leaderboard.service.ScoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class QuizLearningServiceImpl implements QuizLearningService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizAttemptAnswerRepository attemptAnswerRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final LessonRepository lessonRepository;
    private final ScoringService scoringService;
    private final ObservabilityMetrics observabilityMetrics;
    private final Clock clock;
    private final TransactionTemplate requiresNewTxTemplate;
    private final TransactionTemplate readOnlyTxTemplate;

    private static final int MAX_ATTEMPT_ALLOCATION_RETRIES = 25;

    public QuizLearningServiceImpl(
            QuizRepository quizRepository,
            QuestionRepository questionRepository,
            AnswerRepository answerRepository,
            QuizAttemptRepository attemptRepository,
            QuizAttemptAnswerRepository attemptAnswerRepository,
            CourseEnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            LessonRepository lessonRepository,
            ScoringService scoringService,
            ObservabilityMetrics observabilityMetrics
    ) {
        this(quizRepository, questionRepository, answerRepository, attemptRepository,
             attemptAnswerRepository, enrollmentRepository, userRepository, lessonRepository,
             scoringService, observabilityMetrics, Clock.systemUTC(), null);
    }

    public QuizLearningServiceImpl(
            QuizRepository quizRepository,
            QuestionRepository questionRepository,
            AnswerRepository answerRepository,
            QuizAttemptRepository attemptRepository,
            QuizAttemptAnswerRepository attemptAnswerRepository,
            CourseEnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            LessonRepository lessonRepository,
            ScoringService scoringService,
            ObservabilityMetrics observabilityMetrics,
            Clock clock
    ) {
        this(quizRepository, questionRepository, answerRepository, attemptRepository,
             attemptAnswerRepository, enrollmentRepository, userRepository, lessonRepository,
             scoringService, observabilityMetrics, clock, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public QuizLearningServiceImpl(
            QuizRepository quizRepository,
            QuestionRepository questionRepository,
            AnswerRepository answerRepository,
            QuizAttemptRepository attemptRepository,
            QuizAttemptAnswerRepository attemptAnswerRepository,
            CourseEnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            LessonRepository lessonRepository,
            ScoringService scoringService,
            ObservabilityMetrics observabilityMetrics,
            Clock clock,
            @org.springframework.beans.factory.annotation.Autowired(required = false) PlatformTransactionManager transactionManager
    ) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.attemptRepository = attemptRepository;
        this.attemptAnswerRepository = attemptAnswerRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.lessonRepository = lessonRepository;
        this.scoringService = scoringService;
        this.observabilityMetrics = observabilityMetrics;
        this.clock = clock != null ? clock : Clock.systemUTC();
        if (transactionManager != null) {
            TransactionTemplate writeTemplate = new TransactionTemplate(transactionManager);
            writeTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            this.requiresNewTxTemplate = writeTemplate;

            TransactionTemplate readTemplate = new TransactionTemplate(transactionManager);
            readTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            readTemplate.setReadOnly(true);
            this.readOnlyTxTemplate = readTemplate;
        } else {
            this.requiresNewTxTemplate = null;
            this.readOnlyTxTemplate = null;
        }
    }

    // ==========================================
    // GET QUIZ FOR STUDENT
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public QuizLearningRes getQuizForStudent(Long quizId) {
        Quiz quiz = getPublishedQuiz(quizId);
        validateQuizAccess(quiz);

        List<Question> questions = questionRepository.findByQuizIdOrderBySortOrderAsc(quizId);

        List<Long> questionIds = questions.stream().map(Question::getId).collect(Collectors.toList());
        Map<Long, List<Answer>> answersByQuestionId = questionIds.isEmpty() ? Map.of() :
                answerRepository.findByQuestionIdInOrderBySortOrderAsc(questionIds).stream()
                        .collect(Collectors.groupingBy(a -> a.getQuestion().getId()));

        List<QuestionLearningRes> questionResList = questions.stream().map(q -> {
            List<AnswerLearningRes> answerResList = answersByQuestionId
                    .getOrDefault(q.getId(), List.of())
                    .stream()
                    .map(a -> AnswerLearningRes.builder()
                            .id(a.getId())
                            .content(a.getContent())
                            .sortOrder(a.getSortOrder())
                            .build())
                    .collect(Collectors.toList());

            return QuestionLearningRes.builder()
                    .id(q.getId())
                    .questionType(q.getQuestionType() != null ? q.getQuestionType().name() : null)
                    .content(q.getContent())
                    .audioUrl(q.getAudioUrl())
                    .imageUrl(q.getImageUrl())
                    .points(q.getPoints())
                    .sortOrder(q.getSortOrder())
                    .answers(answerResList)
                    .build();
        }).collect(Collectors.toList());

        return QuizLearningRes.builder()
                .id(quiz.getId())
                .courseId(quiz.getCourse() != null ? quiz.getCourse().getId() : null)
                .lessonId(quiz.getLesson() != null ? quiz.getLesson().getId() : null)
                .title(quiz.getTitle())
                .description(quiz.getDescription())
                .timeLimitMinutes(quiz.getTimeLimitMinutes())
                .passingScore(quiz.getPassingScore())
                .maxAttempts(quiz.getMaxAttempts())
                .questions(questionResList)
                .build();
    }

    // ==========================================
    // START ATTEMPT
    // ==========================================

    @Override
    public QuizAttemptStartRes startAttempt(Long quizId) {
        StartAttemptContext ctx = executeInReadOnly(() -> {
            Quiz quiz = getPublishedQuiz(quizId);
            validateQuizAccess(quiz);
            User user = getCurrentUser();
            return new StartAttemptContext(user, quiz);
        });

        Quiz quiz = ctx.quiz();
        User user = ctx.user();
        Integer maxAttempts = quiz.getMaxAttempts();
        boolean hasFiniteLimit = maxAttempts != null && maxAttempts > 0;

        for (int attemptIdx = 0; attemptIdx < MAX_ATTEMPT_ALLOCATION_RETRIES; attemptIdx++) {
            try {
                QuizAttempt saved = executeInRequiresNew(() -> {
                    Integer maxAttemptNumber = attemptRepository.findMaxAttemptNumberByUserIdAndQuizId(user.getId(), quizId);
                    int nextAttemptNumber = (maxAttemptNumber == null ? 0 : maxAttemptNumber) + 1;

                    if (hasFiniteLimit && nextAttemptNumber > maxAttempts) {
                        throw new AppException(ErrorCode.QUIZ_MAX_ATTEMPTS_REACHED);
                    }

                    LocalDateTime startedAt = LocalDateTime.now(clock);
                    LocalDateTime expiresAt = null;
                    if (quiz.getTimeLimitMinutes() != null && quiz.getTimeLimitMinutes() > 0) {
                        expiresAt = startedAt.plusMinutes(quiz.getTimeLimitMinutes());
                    }

                    QuizAttempt attempt = QuizAttempt.builder()
                            .user(user)
                            .quiz(quiz)
                            .attemptNumber(nextAttemptNumber)
                            .startedAt(startedAt)
                            .expiresAt(expiresAt)
                            .status(QuizAttemptStatus.IN_PROGRESS)
                            .build();

                    return attemptRepository.saveAndFlush(attempt);
                });

                long remainingAttempts = hasFiniteLimit ? Math.max(0L, maxAttempts - saved.getAttemptNumber()) : -1L;

                return QuizAttemptStartRes.builder()
                        .attemptId(saved.getId())
                        .quizId(quizId)
                        .startedAt(saved.getStartedAt())
                        .expiresAt(saved.getExpiresAt())
                        .status(saved.getStatus().name())
                        .maxAttempts(maxAttempts)
                        .remainingAttempts(remainingAttempts < 0 ? null : remainingAttempts)
                        .build();
            } catch (DataIntegrityViolationException | CannotAcquireLockException ex) {
                // Another concurrent request won this attempt_number slot; retry in a fresh REQUIRES_NEW transaction
                // so the next iteration observes the committed MAX(attemptNumber) and enforces maxAttempts accurately.
            }
        }

        throw new AppException(ErrorCode.QUIZ_MAX_ATTEMPTS_REACHED);
    }

    private <T> T executeInRequiresNew(java.util.function.Supplier<T> action) {
        if (requiresNewTxTemplate != null) {
            return requiresNewTxTemplate.execute(status -> action.get());
        }
        return action.get();
    }

    private <T> T executeInReadOnly(java.util.function.Supplier<T> action) {
        if (readOnlyTxTemplate != null) {
            return readOnlyTxTemplate.execute(status -> action.get());
        }
        return action.get();
    }

    private record StartAttemptContext(User user, Quiz quiz) {}

    // ==========================================
    // SUBMIT ATTEMPT
    // ==========================================

    @Override
    @Transactional
    public QuizResultRes submitAttempt(Long quizId, QuizSubmitReq req) {
        Quiz quiz = getPublishedQuiz(quizId);
        validateQuizPublication(quiz);
        User user = getCurrentUser();

        QuizAttempt attempt = attemptRepository.findByIdForUpdate(req.getAttemptId())
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_ATTEMPT_NOT_FOUND));

        // Ownership check
        if (!attempt.getUser().getId().equals(user.getId())) {
            throw new AppException(ErrorCode.QUIZ_ATTEMPT_FORBIDDEN);
        }

        // Quiz match check
        if (!attempt.getQuiz().getId().equals(quizId)) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        // Enrollment check
        Course course = quiz.getCourse() != null ? quiz.getCourse() :
                (quiz.getLesson() != null ? quiz.getLesson().getCourse() : null);
        if (course != null) {
            boolean isEnrolled = enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(
                    user.getId(), course.getId(), EnrollmentAccessPolicy.ACCESSIBLE_STATUSES);
            if (!isEnrolled) {
                throw new AppException(ErrorCode.FORBIDDEN_ACCESS);
            }
        }

        // Idempotent retry / status check after ownership, quiz match, and enrollment checks
        if (attempt.getStatus() == QuizAttemptStatus.SUBMITTED) {
            return buildResultRes(attempt, quiz);
        }
        if (attempt.getStatus() == QuizAttemptStatus.EXPIRED) {
            throw new AppException(ErrorCode.QUIZ_ATTEMPT_EXPIRED);
        }
        if (attempt.getStatus() != QuizAttemptStatus.IN_PROGRESS) {
            throw new AppException(ErrorCode.QUIZ_ATTEMPT_ALREADY_SUBMITTED);
        }

        // Time limit check: use persisted server-owned expiresAt if available, fallback to startedAt calculation
        LocalDateTime deadline = null;
        if (attempt.getExpiresAt() != null) {
            deadline = attempt.getExpiresAt().plusSeconds(30);
        } else if (quiz.getTimeLimitMinutes() != null && quiz.getTimeLimitMinutes() > 0) {
            // Add a 30-second grace period for network latency
            deadline = attempt.getStartedAt()
                    .plusMinutes(quiz.getTimeLimitMinutes())
                    .plusSeconds(30);
        }

        if (deadline != null && LocalDateTime.now(clock).isAfter(deadline)) {
            attempt.setStatus(QuizAttemptStatus.EXPIRED);
            attemptRepository.save(attempt);
            throw new AppException(ErrorCode.QUIZ_ATTEMPT_EXPIRED);
        }

        // Fetch all questions and build answer lookup
        List<Question> questions = questionRepository.findByQuizIdOrderBySortOrderAsc(quizId);
        Set<Long> quizQuestionIds = questions.stream().map(Question::getId).collect(Collectors.toSet());

        // Validate submitted answers:
        // 1. Cannot be null or empty
        // 2. Prevent duplicate payload manipulation
        // 3. Ensure every submitted questionId belongs to the current quiz
        // 4. Cannot exceed total questions in quiz (structure overflow protection)
        if (req.getAnswers() == null || req.getAnswers().isEmpty()) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Danh sách câu trả lời không được rỗng");
        }

        java.util.Set<Long> seenQuestionIds = new java.util.HashSet<>();
        for (QuizSubmitAnswerReq ansReq : req.getAnswers()) {
            if (ansReq.getQuestionId() == null) {
                throw new AppException(ErrorCode.INVALID_REQUEST, "questionId không được để trống");
            }
            if (!seenQuestionIds.add(ansReq.getQuestionId())) {
                throw new AppException(ErrorCode.INVALID_REQUEST,
                        "Dữ liệu nộp bài chứa câu hỏi trùng lặp: " + ansReq.getQuestionId());
            }
            if (!quizQuestionIds.contains(ansReq.getQuestionId())) {
                throw new AppException(ErrorCode.INVALID_REQUEST,
                        "Câu hỏi không thuộc bài kiểm tra này: " + ansReq.getQuestionId());
            }
        }

        if (req.getAnswers().size() > questions.size()) {
            throw new AppException(ErrorCode.INVALID_REQUEST,
                    "Số lượng câu trả lời vượt quá số lượng câu hỏi của bài kiểm tra");
        }

        // Pre-fetch all answers for this quiz's questions for scoring
        List<Long> questionIds = questions.stream().map(Question::getId).collect(Collectors.toList());
        Map<Long, List<Answer>> answersByQuestion = questionIds.isEmpty() ? Map.of() :
                answerRepository.findByQuestionIdInOrderBySortOrderAsc(questionIds).stream()
                        .collect(Collectors.groupingBy(a -> a.getQuestion().getId()));

        // Build a map from submitted answers: questionId -> QuizSubmitAnswerReq
        Map<Long, QuizSubmitAnswerReq> submittedMap = req.getAnswers().stream()
                .collect(Collectors.toMap(QuizSubmitAnswerReq::getQuestionId, a -> a));

        int totalQuestions = questions.size();
        int correctCount = 0;
        int wrongCount = 0;
        BigDecimal totalScore = BigDecimal.ZERO;

        // Process each question
        for (Question question : questions) {
            QuizSubmitAnswerReq submitted = submittedMap.get(question.getId());
            List<Answer> questionAnswers = answersByQuestion.getOrDefault(question.getId(), List.of());

            boolean isCorrect = false;
            BigDecimal pointsEarned = BigDecimal.ZERO;
            Answer selectedAnswer = null;
            String userAnswerText = null;
            BigDecimal maxPoints = question.getPoints() != null ? question.getPoints() : BigDecimal.ONE;

            if (submitted != null) {
                QuestionType type = question.getQuestionType();

                // Structural validation: reject payloads that exceed actual question structure
                if ((type == QuestionType.SINGLE_CHOICE || type == QuestionType.TRUE_FALSE)
                        && submitted.getEffectiveAnswerIds().size() > 1) {
                    throw new AppException(ErrorCode.INVALID_REQUEST,
                            "Câu hỏi lựa chọn đơn không được chọn nhiều đáp án: " + question.getId());
                }

                if (type == QuestionType.MULTIPLE_CHOICE && !questionAnswers.isEmpty()
                        && submitted.getEffectiveAnswerIds().size() > questionAnswers.size()) {
                    throw new AppException(ErrorCode.INVALID_REQUEST,
                            "Số lượng đáp án đã chọn vượt quá số lượng đáp án của câu hỏi: " + question.getId());
                }

                if (submitted.getUserAnswerText() != null && submitted.getUserAnswerText().length() > 1000) {
                    throw new AppException(ErrorCode.INVALID_REQUEST,
                            "Nội dung câu trả lời tự luận không được vượt quá 1000 ký tự");
                }

                if (type == QuestionType.SINGLE_CHOICE || type == QuestionType.TRUE_FALSE) {
                    List<Long> effectiveIds = submitted.getEffectiveAnswerIds();
                    Long chosenId = !effectiveIds.isEmpty() ? effectiveIds.get(0) : submitted.getAnswerId();

                    if (chosenId != null) {
                        selectedAnswer = questionAnswers.stream()
                                .filter(a -> a.getId().equals(chosenId))
                                .findFirst().orElse(null);

                        if (selectedAnswer != null && Boolean.TRUE.equals(selectedAnswer.getIsCorrect())) {
                            isCorrect = true;
                            pointsEarned = maxPoints;
                        }
                    }
                } else if (type == QuestionType.MULTIPLE_CHOICE) {
                    List<Long> effectiveIds = submitted.getEffectiveAnswerIds();
                    java.util.Set<Long> selectedIds = new java.util.HashSet<>(effectiveIds);

                    List<Answer> correctAnswers = questionAnswers.stream()
                            .filter(a -> Boolean.TRUE.equals(a.getIsCorrect()))
                            .toList();
                    List<Answer> wrongAnswers = questionAnswers.stream()
                            .filter(a -> !Boolean.TRUE.equals(a.getIsCorrect()))
                            .toList();

                    java.util.Set<Long> correctIds = correctAnswers.stream()
                            .map(Answer::getId).collect(Collectors.toSet());
                    java.util.Set<Long> wrongIds = wrongAnswers.stream()
                            .map(Answer::getId).collect(Collectors.toSet());

                    List<Answer> selectedAnswerObjects = questionAnswers.stream()
                            .filter(a -> selectedIds.contains(a.getId()))
                            .toList();

                    if (selectedAnswerObjects.size() == 1) {
                        selectedAnswer = selectedAnswerObjects.get(0);
                    }
                    if (!selectedAnswerObjects.isEmpty()) {
                        userAnswerText = selectedAnswerObjects.stream()
                                .map(Answer::getContent)
                                .collect(Collectors.joining(", "));
                    }

                    if (!selectedIds.isEmpty() && !correctIds.isEmpty()) {
                        long correctSelected = selectedIds.stream().filter(correctIds::contains).count();
                        long wrongSelected = selectedIds.stream().filter(wrongIds::contains).count();

                        // Exact match
                        if (correctSelected == correctIds.size() && wrongSelected == 0) {
                            isCorrect = true;
                            pointsEarned = maxPoints;
                        } else if (correctSelected > 0) {
                            // Partial credit with penalty for wrong selections:
                            // ratio = max(0, (correctSelected - wrongSelected) / totalCorrect)
                            double ratio = Math.max(0.0, (double) (correctSelected - wrongSelected) / (double) correctIds.size());
                            pointsEarned = maxPoints.multiply(BigDecimal.valueOf(ratio))
                                    .setScale(2, java.math.RoundingMode.HALF_UP);
                            isCorrect = pointsEarned.compareTo(maxPoints) == 0;
                        }
                    }
                } else if (type == QuestionType.FILL_BLANK) {
                    userAnswerText = submitted.getUserAnswerText();
                    if (userAnswerText != null && !userAnswerText.trim().isEmpty()) {
                        String normalizedUser = normalizeText(userAnswerText);
                        boolean matched = questionAnswers.stream()
                                .filter(a -> Boolean.TRUE.equals(a.getIsCorrect()))
                                .anyMatch(a -> normalizeText(a.getContent()).equals(normalizedUser));

                        if (matched) {
                            isCorrect = true;
                            pointsEarned = maxPoints;
                        }
                    }
                } else {
                    // MATCHING, LISTENING, REORDER
                    userAnswerText = submitted.getUserAnswerText();
                    if (submitted.getAnswerId() != null) {
                        selectedAnswer = questionAnswers.stream()
                                .filter(a -> a.getId().equals(submitted.getAnswerId()))
                                .findFirst().orElse(null);
                    }
                }
            }

            if (isCorrect) {
                correctCount++;
            } else {
                wrongCount++;
            }
            totalScore = totalScore.add(pointsEarned);

            // Save QuizAttemptAnswer
            QuizAttemptAnswer attemptAnswer = QuizAttemptAnswer.builder()
                    .attempt(attempt)
                    .question(question)
                    .answer(selectedAnswer)
                    .userAnswerText(userAnswerText)
                    .isCorrect(isCorrect)
                    .pointsEarned(pointsEarned)
                    .build();
            attemptAnswerRepository.save(attemptAnswer);
        }

        // Update attempt
        attempt.setSubmittedAt(LocalDateTime.now(clock));
        attempt.setScore(totalScore);
        attempt.setTotalQuestions(totalQuestions);
        attempt.setCorrectCount(correctCount);
        attempt.setWrongCount(wrongCount);
        attempt.setStatus(QuizAttemptStatus.SUBMITTED);

        // Determine passed
        BigDecimal passingScore = quiz.getPassingScore() != null ? quiz.getPassingScore() : BigDecimal.ZERO;
        attempt.setPassed(totalScore.compareTo(passingScore) >= 0);

        attemptRepository.save(attempt);

        // Record quiz submission metric for monitoring (quiz_id omitted to prevent high cardinality)
        observabilityMetrics.recordQuizSubmission(Boolean.TRUE.equals(attempt.getPassed()));
        
        if (Boolean.TRUE.equals(attempt.getPassed())) {
            scoringService.addXp(user.getId(), "QUIZ_PASSED", 200, quiz.getId(), "Vượt qua bài kiểm tra: " + quiz.getTitle());
        }

        return buildResultRes(attempt, quiz);
    }

    // ==========================================
    // GET ATTEMPT RESULT
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public QuizResultRes getAttemptResult(Long quizId, Long attemptId) {
        QuizAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_ATTEMPT_NOT_FOUND));

        if (!attempt.getQuiz().getId().equals(quizId)) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        // Ownership or admin check
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentEmail = auth.getName();
        boolean isAdminOrSuperAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SUPER_ADMIN"));

        if (!isAdminOrSuperAdmin && !attempt.getUser().getEmail().equals(currentEmail)) {
            throw new AppException(ErrorCode.QUIZ_ATTEMPT_FORBIDDEN);
        }

        Quiz quiz = attempt.getQuiz();
        return buildResultRes(attempt, quiz);
    }

    // ==========================================
    // MY ATTEMPTS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QuizAttemptSummaryRes> getMyAttempts(Pageable pageable) {
        User user = getCurrentUser();

        int page = pageable != null ? pageable.getPageNumber() : 0;
        int size = pageable != null ? pageable.getPageSize() : 10;
        if (page < 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Page index must not be less than zero");
        }
        if (size <= 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Page size must not be less than one");
        }
        if (size > 100) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Page size must not be greater than 100");
        }

        // Enforce deterministic sorting: startedAt DESC, id DESC
        Pageable deterministicPageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Order.desc("startedAt"), Sort.Order.desc("id"))
        );

        Page<QuizAttempt> attemptPage = attemptRepository.findByUserId(user.getId(), deterministicPageable);

        List<QuizAttemptSummaryRes> content = attemptPage.getContent().stream().map(a -> {
            Quiz quiz = a.getQuiz();
            return QuizAttemptSummaryRes.builder()
                    .attemptId(a.getId())
                    .quizId(quiz.getId())
                    .quizTitle(quiz.getTitle())
                    .score(a.getScore())
                    .passingScore(quiz.getPassingScore())
                    .totalQuestions(a.getTotalQuestions())
                    .correctCount(a.getCorrectCount())
                    .passed(a.getPassed())
                    .status(a.getStatus() != null ? a.getStatus().name() : null)
                    .startedAt(a.getStartedAt())
                    .expiresAt(a.getExpiresAt())
                    .submittedAt(a.getSubmittedAt())
                    .build();
        }).collect(Collectors.toList());

        return PageResponse.<QuizAttemptSummaryRes>builder()
                .currentPage(attemptPage.getNumber())
                .pageSize(attemptPage.getSize())
                .totalPages(attemptPage.getTotalPages())
                .totalElements(attemptPage.getTotalElements())
                .data(content)
                .build();
    }

    // ==========================================
    // DISCOVERY
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<QuizDiscoveryRes> getLessonQuizzes(Long lessonId) {
        User user = getCurrentUser();

        // Validate that lesson exists and satisfies publication policy
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        if (lesson.getStatus() != CourseStatus.PUBLISHED) {
            throw new AppException(ErrorCode.LESSON_NOT_FOUND);
        }
        if (lesson.getSection() != null && lesson.getSection().getStatus() != CourseStatus.PUBLISHED) {
            throw new AppException(ErrorCode.LESSON_NOT_FOUND);
        }
        if (lesson.getCourse() != null && lesson.getCourse().getStatus() != CourseStatus.PUBLISHED) {
            throw new AppException(ErrorCode.LESSON_NOT_FOUND);
        }

        // Student must be enrolled in the course (checked once per request)
        Course lessonCourse = lesson.getCourse();
        Map<Long, Boolean> courseAccessCache = new HashMap<>();
        if (lessonCourse != null) {
            boolean isEnrolled = enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(
                    user.getId(), lessonCourse.getId(), EnrollmentAccessPolicy.ACCESSIBLE_STATUSES);
            if (!isEnrolled) {
                throw new AppException(ErrorCode.FORBIDDEN_ACCESS);
            }
            courseAccessCache.put(lessonCourse.getId(), true);
        }

        List<Quiz> quizzes = quizRepository.findByLessonIdAndStatus(lessonId, QuizStatus.PUBLISHED);

        List<Quiz> validQuizzes = quizzes.stream()
                .filter(quiz -> isAccessibleLessonQuiz(quiz, user.getId(), lessonCourse, courseAccessCache))
                .collect(Collectors.toList());

        if (validQuizzes.isEmpty()) {
            return List.of();
        }

        List<Long> quizIds = validQuizzes.stream().map(Quiz::getId).collect(Collectors.toList());

        // Batch fetch question counts per quiz
        Map<Long, Integer> questionCountMap = questionRepository.countQuestionsByQuizIds(quizIds)
                .stream()
                .collect(Collectors.toMap(
                        r -> (Long) r[0],
                        r -> ((Number) r[1]).intValue()
                ));

        // Batch fetch used attempt counts per quiz
        Map<Long, Long> usedAttemptsMap = attemptRepository.countAttemptsByUserIdAndQuizIds(user.getId(), quizIds)
                .stream()
                .collect(Collectors.toMap(
                        r -> (Long) r[0],
                        r -> ((Number) r[1]).longValue()
                ));

        // Batch fetch latest attempt per quiz directly from DB (1 row per quiz, deterministic startedAt DESC, id DESC)
        Map<Long, QuizAttemptRepository.LatestQuizAttemptProjection> latestAttemptMap =
                attemptRepository.findLatestAttemptsByUserIdAndQuizIds(user.getId(), quizIds)
                        .stream()
                        .collect(Collectors.toMap(
                                QuizAttemptRepository.LatestQuizAttemptProjection::getQuizId,
                                p -> p,
                                (p1, p2) -> p1
                        ));

        return validQuizzes.stream()
                .sorted(Comparator.comparing(Quiz::getId))
                .map(quiz -> {
                    int questionCount = questionCountMap.getOrDefault(quiz.getId(), 0);
                    QuizAttemptRepository.LatestQuizAttemptProjection latestAttempt = latestAttemptMap.get(quiz.getId());

                    long remainingAttempts = -1; // unlimited
                    if (quiz.getMaxAttempts() != null && quiz.getMaxAttempts() > 0) {
                        long usedAttempts = usedAttemptsMap.getOrDefault(quiz.getId(), 0L);
                        remainingAttempts = quiz.getMaxAttempts() - usedAttempts;
                        if (remainingAttempts < 0) remainingAttempts = 0;
                    }

                    return QuizDiscoveryRes.builder()
                            .id(quiz.getId())
                            .courseId(quiz.getCourse() != null ? quiz.getCourse().getId() : null)
                            .lessonId(quiz.getLesson() != null ? quiz.getLesson().getId() : null)
                            .title(quiz.getTitle())
                            .description(quiz.getDescription())
                            .timeLimitMinutes(quiz.getTimeLimitMinutes())
                            .passingScore(quiz.getPassingScore())
                            .maxAttempts(quiz.getMaxAttempts())
                            .questionCount(questionCount)
                            .latestAttemptId(latestAttempt != null ? latestAttempt.getAttemptId() : null)
                            .latestAttemptStatus(latestAttempt != null && latestAttempt.getStatus() != null ? latestAttempt.getStatus().name() : null)
                            .latestScore(latestAttempt != null ? latestAttempt.getScore() : null)
                            .latestPassed(latestAttempt != null ? latestAttempt.getPassed() : null)
                            .remainingAttempts(remainingAttempts < 0 ? null : remainingAttempts)
                            .build();
                })
                .collect(Collectors.toList());
    }

    // ==========================================
    // PRIVATE HELPERS
    // ==========================================

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private Quiz getPublishedQuiz(Long quizId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));
        if (quiz.getStatus() != QuizStatus.PUBLISHED) {
            throw new AppException(ErrorCode.QUIZ_NOT_PUBLISHED);
        }
        return quiz;
    }

    /**
     * Validate enrollment access for quiz.
     * Reuses the same logic as LearningServiceImpl:
     * - If quiz is linked to a course, student must be enrolled.
     * - If quiz is linked to a lesson, check the lesson's course enrollment.
     */
    private void validateQuizPublication(Quiz quiz) {
        Course course = quiz.getCourse();
        Lesson lesson = quiz.getLesson();

        if (lesson != null) {
            // Lesson must be published
            if (lesson.getStatus() != CourseStatus.PUBLISHED) {
                throw new AppException(ErrorCode.QUIZ_NOT_FOUND);
            }
            // Section must be published if present
            if (lesson.getSection() != null && lesson.getSection().getStatus() != CourseStatus.PUBLISHED) {
                throw new AppException(ErrorCode.QUIZ_NOT_FOUND);
            }
            if (course == null) {
                course = lesson.getCourse();
            }
        }

        // Course must be published
        if (course != null && course.getStatus() != CourseStatus.PUBLISHED) {
            throw new AppException(ErrorCode.QUIZ_NOT_FOUND);
        }
    }

    private void validateQuizAccess(Quiz quiz) {
        User user = getCurrentUser();
        validateQuizPublication(quiz);

        Course course = quiz.getCourse();
        if (course == null && quiz.getLesson() != null) {
            course = quiz.getLesson().getCourse();
        }

        if (course == null) return; // no course linkage, allow access

        // Student must be enrolled
        boolean isEnrolled = enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(
                user.getId(), course.getId(), EnrollmentAccessPolicy.ACCESSIBLE_STATUSES);
        if (!isEnrolled) {
            throw new AppException(ErrorCode.FORBIDDEN_ACCESS);
        }
    }

    private boolean isAccessibleLessonQuiz(
            Quiz quiz,
            Long userId,
            Course lessonCourse,
            Map<Long, Boolean> courseAccessCache) {
        if (quiz.getStatus() != QuizStatus.PUBLISHED) {
            return false;
        }
        Course quizCourse = quiz.getCourse();
        if (quizCourse == null) {
            return true;
        }
        if (quizCourse.getStatus() != CourseStatus.PUBLISHED) {
            return false;
        }
        if (lessonCourse != null && Objects.equals(quizCourse.getId(), lessonCourse.getId())) {
            return true;
        }
        return courseAccessCache.computeIfAbsent(
                quizCourse.getId(),
                courseId -> enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(
                        userId, courseId, EnrollmentAccessPolicy.ACCESSIBLE_STATUSES)
        );
    }

    private QuizResultRes buildResultRes(QuizAttempt attempt, Quiz quiz) {
        List<QuizAttemptAnswer> attemptAnswers = attemptAnswerRepository.findByAttemptId(attempt.getId());

        List<Long> questionIds = attemptAnswers.stream()
                .map(aa -> aa.getQuestion().getId())
                .distinct()
                .collect(Collectors.toList());

        Map<Long, List<Answer>> answersByQuestionId = questionIds.isEmpty() ? Map.of() :
                answerRepository.findByQuestionIdInOrderBySortOrderAsc(questionIds).stream()
                        .collect(Collectors.groupingBy(a -> a.getQuestion().getId()));

        // Build correct answer lookup per question
        Map<Long, Answer> correctAnswerMap = new java.util.HashMap<>();
        for (Long qId : questionIds) {
            Answer correctAnswer = answersByQuestionId.getOrDefault(qId, List.of()).stream()
                    .filter(a -> Boolean.TRUE.equals(a.getIsCorrect()))
                    .findFirst()
                    .orElse(null);
            if (correctAnswer != null) {
                correctAnswerMap.put(qId, correctAnswer);
            }
        }

        List<QuizResultAnswerRes> answerResList = attemptAnswers.stream().map(aa -> {
            Question q = aa.getQuestion();
            List<Answer> qAnswers = answersByQuestionId.getOrDefault(q.getId(), List.of());
            List<Answer> correctAnswers = qAnswers.stream()
                    .filter(a -> Boolean.TRUE.equals(a.getIsCorrect()))
                    .toList();

            List<Long> correctAnswerIds = correctAnswers.stream().map(Answer::getId).toList();
            String correctAnswerContent = correctAnswers.stream()
                    .map(Answer::getContent)
                    .collect(Collectors.joining(", "));
            Long firstCorrectAnswerId = correctAnswers.isEmpty() ? null : correctAnswers.get(0).getId();

            String selectedAnswerContent = aa.getAnswer() != null ? aa.getAnswer().getContent() : null;
            String userAnswerText = aa.getUserAnswerText();
            if (selectedAnswerContent == null && userAnswerText != null) {
                selectedAnswerContent = userAnswerText;
            }

            List<Long> selectedAnswerIds = null;
            if (aa.getAnswer() != null) {
                selectedAnswerIds = List.of(aa.getAnswer().getId());
            }

            return QuizResultAnswerRes.builder()
                    .questionId(q.getId())
                    .questionContent(q.getContent())
                    .questionType(q.getQuestionType() != null ? q.getQuestionType().name() : null)
                    .selectedAnswerId(aa.getAnswer() != null ? aa.getAnswer().getId() : null)
                    .selectedAnswerIds(selectedAnswerIds)
                    .selectedAnswerContent(selectedAnswerContent)
                    .correctAnswerId(firstCorrectAnswerId)
                    .correctAnswerIds(correctAnswerIds)
                    .correctAnswerContent(correctAnswerContent)
                    .userAnswerText(userAnswerText)
                    .isCorrect(aa.getIsCorrect())
                    .pointsEarned(aa.getPointsEarned())
                    .explanation(q.getExplanation())
                    .build();
        }).collect(Collectors.toList());

        return QuizResultRes.builder()
                .attemptId(attempt.getId())
                .quizId(quiz.getId())
                .quizTitle(quiz.getTitle())
                .score(attempt.getScore())
                .passingScore(quiz.getPassingScore())
                .totalQuestions(attempt.getTotalQuestions())
                .correctCount(attempt.getCorrectCount())
                .wrongCount(attempt.getWrongCount())
                .passed(attempt.getPassed())
                .status(attempt.getStatus() != null ? attempt.getStatus().name() : null)
                .startedAt(attempt.getStartedAt())
                .submittedAt(attempt.getSubmittedAt())
                .answers(answerResList)
                .build();
    }

    private String normalizeText(String text) {
        if (text == null) return "";
        return text.trim().replaceAll("\\s+", " ").toLowerCase();
    }
}
