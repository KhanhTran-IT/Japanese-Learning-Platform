package com.japaneselearning.module_learning.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.common.response.PageResponse;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.entity.Lesson;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.repository.LessonRepository;
import com.japaneselearning.module_course.repository.LessonResourceRepository;
import com.japaneselearning.module_course.entity.LessonResource;
import com.japaneselearning.module_course.dto.ResourceRes;
import com.japaneselearning.module_course.repository.CourseSectionRepository;
import com.japaneselearning.module_course.entity.CourseSection;
import com.japaneselearning.module_course.service.CurriculumCacheService;
import com.japaneselearning.module_learning.dto.LearningCurriculumRes;
import com.japaneselearning.module_learning.dto.LearningSectionRes;
import com.japaneselearning.module_learning.dto.LearningLessonItemRes;
import com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import com.japaneselearning.module_learning.dto.LessonLearningRes;
import com.japaneselearning.module_learning.dto.ProgressUpdateReq;
import com.japaneselearning.module_learning.entity.LessonProgress;
import com.japaneselearning.module_learning.repository.LessonProgressRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import com.japaneselearning.module_leaderboard.service.ScoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class LearningServiceImpl implements LearningService {

    private final LessonRepository lessonRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository progressRepository;
    private final UserRepository userRepository;
    private final LessonResourceRepository resourceRepository;
    private final CourseSectionRepository sectionRepository;
    private final ScoringService scoringService;
    private final Clock clock;
    private final TransactionTemplate requiresNewTxTemplate;
    private CurriculumCacheService curriculumCacheService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCurriculumCacheService(CurriculumCacheService curriculumCacheService) {
        this.curriculumCacheService = curriculumCacheService;
    }

    public LearningServiceImpl(
            LessonRepository lessonRepository,
            CourseEnrollmentRepository enrollmentRepository,
            LessonProgressRepository progressRepository,
            UserRepository userRepository,
            LessonResourceRepository resourceRepository,
            CourseSectionRepository sectionRepository,
            ScoringService scoringService
    ) {
        this(lessonRepository, enrollmentRepository, progressRepository, userRepository,
             resourceRepository, sectionRepository, scoringService, Clock.systemUTC(), null);
    }

    public LearningServiceImpl(
            LessonRepository lessonRepository,
            CourseEnrollmentRepository enrollmentRepository,
            LessonProgressRepository progressRepository,
            UserRepository userRepository,
            LessonResourceRepository resourceRepository,
            CourseSectionRepository sectionRepository,
            ScoringService scoringService,
            Clock clock
    ) {
        this(lessonRepository, enrollmentRepository, progressRepository, userRepository,
             resourceRepository, sectionRepository, scoringService, clock, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public LearningServiceImpl(
            LessonRepository lessonRepository,
            CourseEnrollmentRepository enrollmentRepository,
            LessonProgressRepository progressRepository,
            UserRepository userRepository,
            LessonResourceRepository resourceRepository,
            CourseSectionRepository sectionRepository,
            ScoringService scoringService,
            Clock clock,
            @org.springframework.beans.factory.annotation.Autowired(required = false) PlatformTransactionManager transactionManager
    ) {
        this.lessonRepository = lessonRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.progressRepository = progressRepository;
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
        this.sectionRepository = sectionRepository;
        this.scoringService = scoringService;
        this.clock = clock != null ? clock : Clock.systemUTC();
        if (transactionManager != null) {
            TransactionTemplate template = new TransactionTemplate(transactionManager);
            template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            this.requiresNewTxTemplate = template;
        } else {
            this.requiresNewTxTemplate = null;
        }
    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public LessonLearningRes getLessonDetail(Long lessonId) {
        LessonAccessContext context = validateAndGetLessonAccess(lessonId);

        // Fetch progress
        LessonProgress progress = progressRepository.findByUserIdAndLessonId(context.user().getId(), lessonId)
                .orElse(null);

        return LessonLearningRes.builder()
                .id(context.lesson().getId())
                .title(context.lesson().getTitle())
                .slug(context.lesson().getSlug())
                .content(context.lesson().getContent())
                .videoUrl(context.lesson().getVideoUrl())
                .isPreview(context.lesson().getIsPreview())
                .sortOrder(context.lesson().getSortOrder())
                .durationMinutes(context.lesson().getDurationMinutes())
                .watchedPercent(progress != null ? progress.getWatchedPercent() : 0.0)
                .isCompleted(progress != null ? progress.getIsCompleted() : false)
                .build();
    }

    @Override
    @Transactional
    public void updateProgress(Long lessonId, ProgressUpdateReq req) {
        LessonAccessContext context = validateAndGetLessonAccess(lessonId);

        Double newWatchedPercent = req.getWatchedPercent() != null ? req.getWatchedPercent() : 0.0;
        Boolean newIsCompleted = Boolean.TRUE.equals(req.getIsCompleted());
        LocalDateTime newCompletedAt = newIsCompleted ? LocalDateTime.now(clock) : null;

        upsertLessonProgress(context.user(), context.lesson(), newWatchedPercent, newIsCompleted, newCompletedAt);
        recalculateEnrollmentProgress(context.user(), context.lesson());
    }

    @Override
    @Transactional
    public void completeLesson(Long lessonId) {
        LessonAccessContext context = validateAndGetLessonAccess(lessonId);

        upsertLessonProgress(context.user(), context.lesson(), 100.0, true, LocalDateTime.now(clock));
        recalculateEnrollmentProgress(context.user(), context.lesson());
    }

    public static final int DEFAULT_RESOURCE_PAGE_SIZE = 50;
    public static final int MAX_RESOURCE_PAGE_SIZE = 100;

    @Override
    @Transactional(readOnly = true)
    public List<ResourceRes> getLessonResources(Long lessonId) {
        return getLessonResources(lessonId, 0, DEFAULT_RESOURCE_PAGE_SIZE).getData();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ResourceRes> getLessonResources(Long lessonId, int page, int size) {
        // Validate access before fetching resources
        validateAndGetLessonAccess(lessonId);

        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_RESOURCE_PAGE_SIZE);

        Page<LessonResource> resourcePage = resourceRepository.findPageByLessonId(
                lessonId,
                PageRequest.of(boundedPage, boundedSize)
        );

        return PageResponse.<ResourceRes>builder()
                .currentPage(resourcePage.getNumber())
                .pageSize(resourcePage.getSize())
                .totalPages(resourcePage.getTotalPages())
                .totalElements(resourcePage.getTotalElements())
                .data(resourcePage.getContent().stream()
                        .map(this::mapToResourceRes)
                        .toList())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public LearningCurriculumRes getLessonCurriculum(Long lessonId) {
        return getLessonCurriculum(lessonId, null, 50);
    }

    @Override
    @Transactional(readOnly = true)
    public LearningCurriculumRes getLessonCurriculum(Long lessonId, Integer page, int size) {
        LessonAccessContext context = validateAndGetLessonAccess(lessonId);
        Lesson currentLesson = context.lesson();
        CourseSection currentSection = currentLesson.getSection();
        Long courseId = currentLesson.getCourse().getId();
        User user = context.user();

        int boundedSize = Math.min(Math.max(size, 1), 100);
        int targetPage;
        if (page != null) {
            targetPage = Math.max(page, 0);
        } else {
            long lessonsBefore = lessonRepository.countPublishedLessonsBefore(
                    courseId,
                    CourseStatus.PUBLISHED,
                    CourseStatus.PUBLISHED,
                    currentSection.getSortOrder(),
                    currentSection.getId(),
                    currentLesson.getSortOrder(),
                    currentLesson.getId()
            );
            targetPage = (int) (lessonsBefore / boundedSize);
        }

        // Targeted 1-row neighbor queries preserving cross-section ordering
        Pageable singleRow = PageRequest.of(0, 1);
        List<Long> prevIds = lessonRepository.findPreviousPublishedLessonIds(
                courseId, CourseStatus.PUBLISHED, CourseStatus.PUBLISHED,
                currentSection.getSortOrder(), currentSection.getId(),
                currentLesson.getSortOrder(), currentLesson.getId(), singleRow);
        Long previousLessonId = prevIds.isEmpty() ? null : prevIds.get(0);

        List<Long> nextIds = lessonRepository.findNextPublishedLessonIds(
                courseId, CourseStatus.PUBLISHED, CourseStatus.PUBLISHED,
                currentSection.getSortOrder(), currentSection.getId(),
                currentLesson.getSortOrder(), currentLesson.getId(), singleRow);
        Long nextLessonId = nextIds.isEmpty() ? null : nextIds.get(0);

        // Fetch course-level published metadata page (from shared versioned cache if available, never user progress)
        CurriculumCacheService.CachedCurriculumPage cachedPage = curriculumCacheService != null
                ? curriculumCacheService.getCachedPage(courseId, targetPage, boundedSize)
                : null;

        long totalElements;
        int totalPages;
        List<CurriculumCacheService.CachedLessonMetadata> pageLessons;

        if (cachedPage != null && cachedPage.getLessons() != null) {
            totalElements = cachedPage.getTotalElements();
            totalPages = cachedPage.getTotalPages();
            pageLessons = cachedPage.getLessons();
        } else {
            Page<LessonRepository.LessonCurriculumProjection> lessonPage =
                    lessonRepository.findPublishedCurriculumLessonPageByCourseId(
                            courseId, CourseStatus.PUBLISHED, CourseStatus.PUBLISHED,
                            PageRequest.of(targetPage, boundedSize));

            totalElements = lessonPage.getTotalElements();
            totalPages = lessonPage.getTotalPages();
            pageLessons = lessonPage.getContent().stream()
                    .map(l -> CurriculumCacheService.CachedLessonMetadata.builder()
                            .id(l.getId())
                            .sectionId(l.getSectionId())
                            .sectionTitle(l.getSectionTitle())
                            .sectionSortOrder(l.getSectionSortOrder())
                            .title(l.getTitle())
                            .sortOrder(l.getSortOrder())
                            .durationMinutes(l.getDurationMinutes())
                            .isPreview(l.getIsPreview())
                            .build())
                    .toList();

            if (curriculumCacheService != null) {
                curriculumCacheService.putCachedPage(
                        courseId,
                        targetPage,
                        boundedSize,
                        CurriculumCacheService.CachedCurriculumPage.builder()
                                .totalElements(totalElements)
                                .totalPages(totalPages)
                                .lessons(pageLessons)
                                .build()
                );
            }
        }

        // Load user-specific progress ONLY for the bounded lessons on this page (never cached globally)
        List<Long> pageLessonIds = pageLessons.stream()
                .map(CurriculumCacheService.CachedLessonMetadata::getId)
                .toList();

        Map<Long, LessonProgressRepository.LessonProgressSummaryProjection> progressMap = pageLessonIds.isEmpty()
                ? Collections.emptyMap()
                : progressRepository.findProgressSummariesByUserIdAndLessonIds(user.getId(), pageLessonIds)
                        .stream()
                        .collect(Collectors.toMap(
                                LessonProgressRepository.LessonProgressSummaryProjection::getLessonId,
                                p -> p,
                                (existing, replacement) -> existing
                        ));

        // Assemble sections preserving query order (section.sortOrder ASC, section.id ASC, lesson.sortOrder ASC, lesson.id ASC)
        Map<Long, LearningSectionRes> sectionMap = new LinkedHashMap<>();
        for (CurriculumCacheService.CachedLessonMetadata l : pageLessons) {
            LearningSectionRes sectionRes = sectionMap.computeIfAbsent(l.getSectionId(), ignored ->
                    LearningSectionRes.builder()
                            .id(l.getSectionId())
                            .title(l.getSectionTitle())
                            .sortOrder(l.getSectionSortOrder())
                            .lessons(new ArrayList<>())
                            .build()
            );

            LessonProgressRepository.LessonProgressSummaryProjection p = progressMap.get(l.getId());
            sectionRes.getLessons().add(LearningLessonItemRes.builder()
                    .id(l.getId())
                    .title(l.getTitle())
                    .sortOrder(l.getSortOrder())
                    .durationMinutes(l.getDurationMinutes())
                    .isPreview(l.getIsPreview())
                    .isCompleted(p != null && Boolean.TRUE.equals(p.getIsCompleted()))
                    .watchedPercent(p != null && p.getWatchedPercent() != null ? p.getWatchedPercent() : 0.0)
                    .build());
        }

        return LearningCurriculumRes.builder()
                .courseId(courseId)
                .courseTitle(currentLesson.getCourse().getTitle())
                .courseSlug(currentLesson.getCourse().getSlug())
                .currentLessonId(lessonId)
                .previousLessonId(previousLessonId)
                .nextLessonId(nextLessonId)
                .currentPage(targetPage)
                .pageSize(boundedSize)
                .totalPages(totalPages)
                .totalElements(totalElements)
                .sections(new ArrayList<>(sectionMap.values()))
                .build();
    }

    // --- Private Helpers ---

    private record LessonAccessContext(User user, Lesson lesson) {}

    private LessonAccessContext validateAndGetLessonAccess(Long lessonId) {
        User user = getCurrentUser();

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        Course course = lesson.getCourse();
        CourseSection section = lesson.getSection();

        // Enforce publication policy: course, section, and lesson must all be PUBLISHED
        if (course == null || course.getStatus() != CourseStatus.PUBLISHED) {
            throw new AppException(ErrorCode.LESSON_NOT_FOUND); 
        }

        if (section == null || section.getStatus() != CourseStatus.PUBLISHED) {
            throw new AppException(ErrorCode.LESSON_NOT_FOUND);
        }

        if (lesson.getStatus() != CourseStatus.PUBLISHED) {
            throw new AppException(ErrorCode.LESSON_NOT_FOUND);
        }

        // Validate enrollment if not a preview lesson
        if (Boolean.FALSE.equals(lesson.getIsPreview())) {
            boolean isEnrolled = enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(
                    user.getId(), course.getId(), EnrollmentAccessPolicy.ACCESSIBLE_STATUSES);
            if (!isEnrolled) {
                throw new AppException(ErrorCode.FORBIDDEN_ACCESS);
            }
        }

        return new LessonAccessContext(user, lesson);
    }

    private void upsertLessonProgress(User user, Lesson lesson, Double watchedPercent, Boolean isCompleted, LocalDateTime completedAt) {
        int updated = executeInRequiresNew(() ->
                progressRepository.updateProgressAtomically(user.getId(), lesson.getId(), watchedPercent, isCompleted, completedAt));

        if (updated == 0) {
            try {
                executeInRequiresNew(() -> {
                    LessonProgress progress = LessonProgress.builder()
                            .user(user)
                            .lesson(lesson)
                            .watchedPercent(watchedPercent)
                            .isCompleted(isCompleted)
                            .completedAt(completedAt)
                            .build();
                    progressRepository.saveAndFlush(progress);
                    return null;
                });
            } catch (DataIntegrityViolationException | CannotAcquireLockException e) {
                // Concurrent insert or transient InnoDB lock contention on first progress creation
                executeInRequiresNew(() ->
                        progressRepository.updateProgressAtomically(user.getId(), lesson.getId(), watchedPercent, isCompleted, completedAt));
            }
        }

        if (Boolean.TRUE.equals(isCompleted)) {
            scoringService.addXp(user.getId(), "LESSON_COMPLETED", 100, lesson.getId(), "Hoàn thành bài học: " + lesson.getTitle());
        }
    }

    private <T> T executeInRequiresNew(java.util.function.Supplier<T> action) {
        if (requiresNewTxTemplate != null) {
            return requiresNewTxTemplate.execute(status -> action.get());
        }
        return action.get();
    }

    private void recalculateEnrollmentProgress(User user, Lesson lesson) {
        Long courseId = lesson.getCourse().getId();
        int completedLessons = progressRepository.countByUserIdAndLessonCourseIdAndIsCompletedTrue(user.getId(), courseId);
        
        Integer totalLessonsObj = lesson.getCourse().getTotalLessons();
        long totalLessons = (totalLessonsObj != null) ? totalLessonsObj.longValue() : 0L;
        
        if (totalLessons == 0L) {
            LessonRepository.CourseTotals totals = lessonRepository.getCourseTotals(courseId);
            totalLessons = (totals != null && totals.getTotalLessons() != null) ? totals.getTotalLessons() : 0L;
        }

        int percent = 0;
        if (totalLessons > 0) {
            percent = (int) ((completedLessons * 100) / totalLessons);
            percent = Math.min(percent, 100);
        }

        enrollmentRepository.updateProgressPercent(user.getId(), courseId, percent);
    }

    private ResourceRes mapToResourceRes(LessonResource resource) {
        return ResourceRes.builder()
                .id(resource.getId())
                .lessonId(resource.getLesson().getId())
                .title(resource.getTitle())
                .resourceType(resource.getResourceType() != null ? resource.getResourceType().name() : null)
                .fileUrl(resource.getFileUrl())
                .fileSize(resource.getFileSize())
                .sortOrder(resource.getSortOrder())
                .createdAt(resource.getCreatedAt())
                .build();
    }
}
