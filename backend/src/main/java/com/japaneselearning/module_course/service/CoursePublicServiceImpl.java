package com.japaneselearning.module_course.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_course.dto.publics.CourseDetailPublicRes;
import com.japaneselearning.module_course.dto.publics.CoursePublicRes;
import com.japaneselearning.module_course.dto.publics.LessonPublicRes;
import com.japaneselearning.module_course.dto.publics.SectionPublicRes;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_course.repository.CourseSectionRepository;
import com.japaneselearning.module_course.repository.LessonRepository;
import com.japaneselearning.module_course.entity.CourseSection;
import com.japaneselearning.module_course.entity.Lesson;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.japaneselearning.module_user.repository.UserRepository;
import com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_learning.repository.LessonProgressRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CoursePublicServiceImpl implements CoursePublicService {

    private final CourseRepository courseRepository;
    private final CourseSectionRepository courseSectionRepository;
    private final LessonRepository lessonRepository;
    private final UserRepository userRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository progressRepository;
    private final DataSource dataSource;

    private volatile Boolean mariaDbDetected;

    @Override
    @Transactional(readOnly = true)
    public Page<CoursePublicRes> getPublishedCourses(String keyword, String level, String courseType, Pageable pageable) {
        List<CourseLevel> parsedLevels = parseLevels(level);

        CourseType parsedCourseType = null;
        if (courseType != null && !courseType.trim().isEmpty()) {
            try {
                parsedCourseType = CourseType.valueOf(courseType.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new AppException(ErrorCode.INVALID_REQUEST, "Loại khóa học không hợp lệ: " + courseType);
            }
        }

        String searchKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        List<CourseLevel> levelsForQuery = parsedLevels.isEmpty() ? List.of(CourseLevel.values()) : parsedLevels;
        Pageable deterministicPageable = withDeterministicSort(pageable);

        Page<Course> courses;
        if (searchKeyword == null) {
            courses = courseRepository.findPublishedCourses(
                    levelsForQuery,
                    parsedLevels.isEmpty(),
                    parsedCourseType,
                    deterministicPageable);
        } else if (isMariaDb()) {
            courses = courseRepository.searchPublishedCoursesMariaDb(
                    levelsForQuery,
                    parsedLevels.isEmpty(),
                    parsedCourseType,
                    searchKeyword,
                    deterministicPageable);
        } else {
            courses = courseRepository.searchPublishedCourses(
                    levelsForQuery,
                    parsedLevels.isEmpty(),
                    parsedCourseType,
                    searchKeyword,
                    deterministicPageable);
        }

        return courses.map(course -> CoursePublicRes.builder()
                .id(course.getId())
                .title(course.getTitle())
                .slug(course.getSlug())
                .shortDescription(course.getShortDescription())
                .thumbnailUrl(course.getThumbnailUrl())
                .level(course.getLevel() != null ? course.getLevel().name() : null)
                .courseType(course.getCourseType() != null ? course.getCourseType().name() : null)
                .originalPrice(course.getOriginalPrice())
                .salePrice(course.getSalePrice())
                .averageRating(course.getAverageRating())
                .totalStudents(course.getTotalStudents())
                .teacherName(course.getTeacher().getFullName())
                .teacherAvatarUrl(course.getTeacher().getAvatarUrl())
                .totalDurationMinutes(course.getTotalDurationMinutes())
                .totalLessons(course.getTotalLessons())
                .build());
    }

    private List<CourseLevel> parseLevels(String levels) {
        if (levels == null || levels.trim().isEmpty()) {
            return Collections.emptyList();
        }

        return java.util.Arrays.stream(levels.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(value -> {
                    try {
                        return CourseLevel.valueOf(value.toUpperCase());
                    } catch (IllegalArgumentException e) {
                        throw new AppException(ErrorCode.INVALID_REQUEST, "Cấp độ khóa học không hợp lệ: " + value);
                    }
                })
                .distinct()
                .toList();
    }

    private Pageable withDeterministicSort(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged()) {
            return PageRequest.of(0, 10, Sort.by(Sort.Order.desc("id")));
        }

        int boundedSize = Math.min(Math.max(pageable.getPageSize(), 1), 100);
        Sort sort = pageable.getSort();
        if (sort.isUnsorted()) {
            sort = Sort.by(Sort.Order.desc("id"));
        } else if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by(Sort.Order.desc("id")));
        }
        return PageRequest.of(pageable.getPageNumber(), boundedSize, sort);
    }

    private boolean isMariaDb() {
        Boolean cached = mariaDbDetected;
        if (cached != null) {
            return cached;
        }
        boolean detected = false;
        if (dataSource != null) {
            try (Connection conn = dataSource.getConnection()) {
                String productName = conn.getMetaData().getDatabaseProductName();
                if (productName != null) {
                    String lower = productName.toLowerCase(Locale.ROOT);
                    detected = lower.contains("mariadb") || lower.contains("mysql");
                }
            } catch (Exception ignored) {
                detected = false;
            }
        }
        mariaDbDetected = detected;
        return detected;
    }

    @Override
    @Transactional(readOnly = true)
    public CourseDetailPublicRes getCourseDetailBySlug(String slug) {
        Course course = courseRepository.findBySlugAndStatus(slug, CourseStatus.PUBLISHED)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        // Use lightweight projections so non-preview LONGTEXT content and media URLs are never fetched
        List<CourseSectionRepository.SectionPublicProjection> sections =
                courseSectionRepository.findPublishedPublicSectionsByCourseId(course.getId(), CourseStatus.PUBLISHED);
        List<LessonRepository.LessonPublicMetadataProjection> allLessons =
                lessonRepository.findPublishedPublicLessonMetadataByCourseId(
                        course.getId(), CourseStatus.PUBLISHED, CourseStatus.PUBLISHED);

        boolean hasPreviewLessons = allLessons.stream()
                .anyMatch(lesson -> Boolean.TRUE.equals(lesson.getIsPreview()));

        Map<Long, LessonRepository.LessonPreviewPayloadProjection> previewPayloadById = hasPreviewLessons
                ? lessonRepository.findPublishedPreviewPayloadsByCourseId(
                                course.getId(), CourseStatus.PUBLISHED, CourseStatus.PUBLISHED)
                        .stream()
                        .collect(Collectors.toMap(
                                LessonRepository.LessonPreviewPayloadProjection::getId,
                                p -> p,
                                (existing, replacement) -> existing
                        ))
                : Collections.emptyMap();

        // Group lessons by section ID in memory
        Map<Long, List<LessonRepository.LessonPublicMetadataProjection>> lessonsBySectionId = allLessons.stream()
                .collect(Collectors.groupingBy(LessonRepository.LessonPublicMetadataProjection::getSectionId));

        List<SectionPublicRes> sectionResList = sections.stream()
                .map(section -> {
                    List<LessonRepository.LessonPublicMetadataProjection> sectionLessons =
                            lessonsBySectionId.getOrDefault(section.getId(), Collections.emptyList());
                    List<LessonPublicRes> lessonResList = sectionLessons.stream()
                            .map(lesson -> mapToLessonPublicRes(lesson, previewPayloadById))
                            .toList();

                    return SectionPublicRes.builder()
                            .id(section.getId())
                            .title(section.getTitle())
                            .description(section.getDescription())
                            .sortOrder(section.getSortOrder())
                            .lessons(lessonResList)
                            .build();
                })
                .toList();

        Boolean isEnrolled = false;
        Long lastLessonId = null;

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            String email = auth.getName();
            Optional<com.japaneselearning.module_user.entity.User> userOpt = userRepository.findByEmail(email);
            if (userOpt.isPresent()) {
                Long userId = userOpt.get().getId();
                if (enrollmentRepository.existsByUserIdAndCourseIdAndStatusIn(userId, course.getId(), EnrollmentAccessPolicy.ACCESSIBLE_STATUSES)) {
                    isEnrolled = true;
                    List<LessonProgressRepository.CourseLatestProgress> latestProgress =
                            progressRepository.findLatestProgressForEachCourseByUserId(userId, List.of(course.getId()));
                    if (!latestProgress.isEmpty() && latestProgress.get(0).getLessonId() != null) {
                        lastLessonId = latestProgress.get(0).getLessonId();
                    }
                }
            }
        }

        return CourseDetailPublicRes.builder()
                .id(course.getId())
                .title(course.getTitle())
                .slug(course.getSlug())
                .shortDescription(course.getShortDescription())
                .description(course.getDescription())
                .thumbnailUrl(course.getThumbnailUrl())
                .level(course.getLevel() != null ? course.getLevel().name() : null)
                .courseType(course.getCourseType() != null ? course.getCourseType().name() : null)
                .originalPrice(course.getOriginalPrice())
                .salePrice(course.getSalePrice())
                .averageRating(course.getAverageRating())
                .totalStudents(course.getTotalStudents())
                .teacherName(course.getTeacher().getFullName())
                .teacherAvatarUrl(course.getTeacher().getAvatarUrl())
                .totalDurationMinutes(course.getTotalDurationMinutes())
                .totalLessons(course.getTotalLessons())
                .isEnrolled(isEnrolled)
                .lastLessonId(lastLessonId)
                .sections(sectionResList)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LessonPublicRes> getPublishedCourseCurriculum(String slug, Pageable pageable) {
        Course course = courseRepository.findBySlugAndStatus(slug, CourseStatus.PUBLISHED)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        int safePage = pageable != null ? Math.max(0, pageable.getPageNumber()) : 0;
        int safeSize = pageable != null ? Math.max(1, Math.min(pageable.getPageSize(), 100)) : 50;
        Pageable boundedPageable = PageRequest.of(safePage, safeSize);

        Page<LessonRepository.LessonPublicMetadataProjection> page =
                lessonRepository.findPublishedPublicLessonMetadataPageByCourseId(
                        course.getId(), CourseStatus.PUBLISHED, CourseStatus.PUBLISHED, boundedPageable);

        List<Long> previewLessonIds = page.getContent().stream()
                .filter(l -> Boolean.TRUE.equals(l.getIsPreview()))
                .map(LessonRepository.LessonPublicMetadataProjection::getId)
                .toList();

        Map<Long, LessonRepository.LessonPreviewPayloadProjection> previewPayloadById = previewLessonIds.isEmpty()
                ? Collections.emptyMap()
                : lessonRepository.findPublishedPreviewPayloadsByLessonIds(
                                previewLessonIds, CourseStatus.PUBLISHED, CourseStatus.PUBLISHED)
                        .stream()
                        .collect(Collectors.toMap(
                                LessonRepository.LessonPreviewPayloadProjection::getId,
                                p -> p,
                                (existing, replacement) -> existing
                        ));

        return page.map(lesson -> mapToLessonPublicRes(lesson, previewPayloadById));
    }

    private LessonPublicRes mapToLessonPublicRes(
            LessonRepository.LessonPublicMetadataProjection lesson,
            Map<Long, LessonRepository.LessonPreviewPayloadProjection> previewPayloadById) {
        LessonPublicRes lessonRes = LessonPublicRes.builder()
                .id(lesson.getId())
                .title(lesson.getTitle())
                .slug(lesson.getSlug())
                .isPreview(lesson.getIsPreview())
                .sortOrder(lesson.getSortOrder())
                .durationMinutes(lesson.getDurationMinutes())
                .build();

        // Data Protection: Expose content and videoUrl exclusively for preview lessons
        if (Boolean.TRUE.equals(lesson.getIsPreview())) {
            LessonRepository.LessonPreviewPayloadProjection previewPayload = previewPayloadById.get(lesson.getId());
            if (previewPayload != null) {
                lessonRes.setContent(previewPayload.getContent());
                lessonRes.setVideoUrl(previewPayload.getVideoUrl());
            }
        } else {
            lessonRes.setContent(null);
            lessonRes.setVideoUrl(null);
        }

        return lessonRes;
    }
}
