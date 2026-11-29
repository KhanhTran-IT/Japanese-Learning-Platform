package com.japaneselearning.module_user.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.common.response.PageResponse;
import com.japaneselearning.module_enrollment.policy.EnrollmentAccessPolicy;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_learning.dto.MyCourseRes;
import com.japaneselearning.module_learning.dto.MyProgressOverviewRes;
import com.japaneselearning.module_learning.repository.LessonProgressRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudentDashboardServiceImpl implements StudentDashboardService {

    static final int DEFAULT_UNPAGINATED_COURSES_LIMIT = 50;
    static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository progressRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MyCourseRes> getMyCourses() {
        return getMyCourses(PageRequest.of(0, DEFAULT_UNPAGINATED_COURSES_LIMIT)).getData();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MyCourseRes> getMyCourses(Pageable pageable) {
        if (pageable == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Pageable must not be null");
        }
        if (pageable.getPageNumber() < 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Page index must not be less than zero");
        }
        if (pageable.getPageSize() <= 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Page size must not be less than one");
        }
        if (pageable.getPageSize() > MAX_PAGE_SIZE) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Page size must not be greater than " + MAX_PAGE_SIZE);
        }

        User user = getCurrentUser();
        Page<CourseEnrollmentRepository.EnrolledCourseProjection> enrollmentPage =
                enrollmentRepository.findAccessibleEnrolledCourses(
                        user.getId(),
                        EnrollmentAccessPolicy.ACCESSIBLE_STATUSES,
                        pageable);

        if (enrollmentPage.isEmpty()) {
            return PageResponse.<MyCourseRes>builder()
                    .currentPage(enrollmentPage.getNumber())
                    .pageSize(enrollmentPage.getSize())
                    .totalPages(enrollmentPage.getTotalPages())
                    .totalElements(enrollmentPage.getTotalElements())
                    .data(List.of())
                    .build();
        }

        List<Long> courseIds = enrollmentPage.getContent().stream()
                .map(CourseEnrollmentRepository.EnrolledCourseProjection::getCourseId)
                .toList();

        // Fetch completed counts per course for this bounded page only
        Map<Long, Integer> completedCountMap = progressRepository
                .countCompletedLessonsByCourseForUser(user.getId(), courseIds)
                .stream()
                .collect(Collectors.toMap(
                        LessonProgressRepository.CourseProgressCount::getCourseId,
                        c -> c.getCompletedCount() != null ? c.getCompletedCount().intValue() : 0,
                        Integer::sum
                ));

        // Fetch latest progress per course for this bounded page only
        Map<Long, LessonProgressRepository.CourseLatestProgress> latestProgressMap = progressRepository
                .findLatestProgressForEachCourseByUserId(user.getId(), courseIds)
                .stream()
                .collect(Collectors.toMap(
                        LessonProgressRepository.CourseLatestProgress::getCourseId,
                        p -> p,
                        (p1, p2) -> p1
                ));

        List<MyCourseRes> data = enrollmentPage.getContent().stream()
                .map(projection -> mapToMyCourseRes(projection, completedCountMap, latestProgressMap))
                .toList();

        return PageResponse.<MyCourseRes>builder()
                .currentPage(enrollmentPage.getNumber())
                .pageSize(enrollmentPage.getSize())
                .totalPages(enrollmentPage.getTotalPages())
                .totalElements(enrollmentPage.getTotalElements())
                .data(data)
                .build();
    }

    private MyCourseRes mapToMyCourseRes(
            CourseEnrollmentRepository.EnrolledCourseProjection projection,
            Map<Long, Integer> completedCountMap,
            Map<Long, LessonProgressRepository.CourseLatestProgress> latestProgressMap) {

        int totalLessons = projection.getTotalLessons() != null ? projection.getTotalLessons() : 0;
        int completedLessons = completedCountMap.getOrDefault(projection.getCourseId(), 0);

        double progressPercent = 0.0;
        if (totalLessons > 0) {
            progressPercent = ((double) completedLessons / totalLessons) * 100.0;
            progressPercent = Math.round(progressPercent * 10.0) / 10.0;
        }

        LessonProgressRepository.CourseLatestProgress lastProgress = latestProgressMap.get(projection.getCourseId());

        return MyCourseRes.builder()
                .courseId(projection.getCourseId())
                .courseName(projection.getCourseName())
                .slug(projection.getSlug())
                .thumbnailUrl(projection.getThumbnailUrl())
                .progressPercent(progressPercent)
                .completedLessons(completedLessons)
                .totalLessons(totalLessons)
                .lastLessonId(lastProgress != null ? lastProgress.getLessonId() : null)
                .lastLessonName(lastProgress != null ? lastProgress.getLessonName() : null)
                .lastLessonSlug(lastProgress != null ? lastProgress.getLessonSlug() : null)
                .enrolledAt(projection.getEnrolledAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public MyProgressOverviewRes getMyProgressOverview() {
        User user = getCurrentUser();

        CourseEnrollmentRepository.EnrollmentOverviewProjection overview =
                enrollmentRepository.getAccessibleEnrollmentOverview(
                        user.getId(), EnrollmentAccessPolicy.ACCESSIBLE_STATUSES);

        long totalEnrolledCourses = overview != null && overview.getTotalEnrolledCourses() != null
                ? overview.getTotalEnrolledCourses()
                : 0L;

        if (totalEnrolledCourses == 0L) {
            return MyProgressOverviewRes.builder()
                    .totalEnrolledCourses(0L)
                    .totalCompletedLessons(0L)
                    .overallProgressPercent(0.0)
                    .build();
        }

        long totalCompletedLessons = progressRepository.countCompletedLessonsInAccessibleCourses(
                user.getId(), EnrollmentAccessPolicy.ACCESSIBLE_STATUSES);

        long globalTotalLessons = overview.getTotalCourseLessons() != null
                ? overview.getTotalCourseLessons()
                : 0L;

        double overallProgressPercent = 0.0;
        if (globalTotalLessons > 0L) {
            overallProgressPercent = ((double) totalCompletedLessons / globalTotalLessons) * 100.0;
            overallProgressPercent = Math.round(overallProgressPercent * 10.0) / 10.0;
        }

        return MyProgressOverviewRes.builder()
                .totalEnrolledCourses(totalEnrolledCourses)
                .totalCompletedLessons(totalCompletedLessons)
                .overallProgressPercent(overallProgressPercent)
                .build();
    }
}
