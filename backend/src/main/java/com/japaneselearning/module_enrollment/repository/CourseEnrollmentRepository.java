package com.japaneselearning.module_enrollment.repository;

import com.japaneselearning.module_enrollment.entity.CourseEnrollment;
import com.japaneselearning.module_enrollment.enums.EnrollmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollment, Long> {
    boolean existsByUserIdAndCourseId(Long userId, Long courseId);

    Optional<CourseEnrollment> findByUserIdAndCourseId(Long userId, Long courseId);

    boolean existsByUserIdAndCourseIdAndStatusIn(Long userId, Long courseId, Collection<EnrollmentStatus> statuses);

    @EntityGraph(attributePaths = {"course"})
    List<CourseEnrollment> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"course"})
    List<CourseEnrollment> findByUserIdAndStatusIn(Long userId, Collection<EnrollmentStatus> statuses);

    interface EnrolledCourseProjection {
        Long getCourseId();
        String getCourseName();
        String getSlug();
        String getThumbnailUrl();
        Integer getTotalLessons();
        LocalDateTime getEnrolledAt();
    }

    @Query(
        value = "SELECT c.id as courseId, c.title as courseName, c.slug as slug, " +
                "c.thumbnailUrl as thumbnailUrl, c.totalLessons as totalLessons, e.enrolledAt as enrolledAt " +
                "FROM CourseEnrollment e " +
                "JOIN e.course c " +
                "WHERE e.user.id = :userId AND e.status IN :statuses " +
                "ORDER BY e.enrolledAt DESC, e.id DESC",
        countQuery = "SELECT COUNT(e.id) FROM CourseEnrollment e " +
                     "WHERE e.user.id = :userId AND e.status IN :statuses"
    )
    Page<EnrolledCourseProjection> findAccessibleEnrolledCourses(
            @Param("userId") Long userId,
            @Param("statuses") Collection<EnrollmentStatus> statuses,
            Pageable pageable);

    interface EnrollmentOverviewProjection {
        Long getTotalEnrolledCourses();
        Long getTotalCourseLessons();
    }

    @Query("SELECT COUNT(e.id) as totalEnrolledCourses, " +
           "       COALESCE(SUM(COALESCE(c.totalLessons, 0)), 0L) as totalCourseLessons " +
           "FROM CourseEnrollment e " +
           "JOIN e.course c " +
           "WHERE e.user.id = :userId AND e.status IN :statuses")
    EnrollmentOverviewProjection getAccessibleEnrollmentOverview(
            @Param("userId") Long userId,
            @Param("statuses") Collection<EnrollmentStatus> statuses);

    @Modifying
    @Query("UPDATE CourseEnrollment e SET e.progressPercent = :percent " +
           "WHERE e.user.id = :userId AND e.course.id = :courseId")
    int updateProgressPercent(@Param("userId") Long userId,
                              @Param("courseId") Long courseId,
                              @Param("percent") Integer percent);

    /**
     * Atomically transitions a reactivatable enrollment (CANCELLED or PAUSED) to ACTIVE.
     * Returns 1 only when the database confirms a real state transition.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE CourseEnrollment e " +
           "SET e.status = :activeStatus " +
           "WHERE e.user.id = :userId " +
           "  AND e.course.id = :courseId " +
           "  AND e.status IN :reactivatableStatuses")
    int reactivateIfInactive(
            @Param("userId") Long userId,
            @Param("courseId") Long courseId,
            @Param("activeStatus") EnrollmentStatus activeStatus,
            @Param("reactivatableStatuses") Collection<EnrollmentStatus> reactivatableStatuses);
}
