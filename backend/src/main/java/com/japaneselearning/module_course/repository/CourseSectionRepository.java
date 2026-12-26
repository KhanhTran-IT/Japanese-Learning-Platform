package com.japaneselearning.module_course.repository;

import com.japaneselearning.module_course.entity.CourseSection;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseSectionRepository extends JpaRepository<CourseSection, Long> {
    @Query("SELECT s FROM CourseSection s WHERE s.course.id = :courseId ORDER BY s.sortOrder ASC, s.id ASC")
    List<CourseSection> findByCourseIdOrderBySortOrderAsc(@Param("courseId") Long courseId);
    List<CourseSection> findByCourseIdAndStatusOrderBySortOrderAsc(Long courseId, com.japaneselearning.module_course.enums.CourseStatus status);
    long countByCourseId(Long courseId);
    boolean existsByCourseIdAndStatus(Long courseId, com.japaneselearning.module_course.enums.CourseStatus status);

    @Query("SELECT MAX(s.sortOrder) FROM CourseSection s WHERE s.course.id = :courseId")
    Optional<Integer> findMaxSortOrderByCourseId(@Param("courseId") Long courseId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"course.teacher"})
    Optional<CourseSection> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"course", "course.teacher"})
    @Query("SELECT s FROM CourseSection s WHERE s.id = :id")
    Optional<CourseSection> findByIdForUpdate(@Param("id") Long id);

    /**
     * Lightweight projection for curriculum section assembly.
     */
    interface SectionCurriculumProjection {
        Long getId();
        String getTitle();
        Integer getSortOrder();
    }

    @Query("SELECT s.id AS id, s.title AS title, s.sortOrder AS sortOrder " +
           "FROM CourseSection s " +
           "WHERE s.course.id = :courseId " +
           "AND s.status = :status " +
           "ORDER BY s.sortOrder ASC, s.id ASC")
    List<SectionCurriculumProjection> findPublishedCurriculumSectionsByCourseId(
            @Param("courseId") Long courseId,
            @Param("status") com.japaneselearning.module_course.enums.CourseStatus status);

    /**
     * Lightweight projection for public course detail section metadata.
     */
    interface SectionPublicProjection {
        Long getId();
        String getTitle();
        String getDescription();
        Integer getSortOrder();
    }

    @Query("SELECT s.id AS id, s.title AS title, s.description AS description, s.sortOrder AS sortOrder " +
           "FROM CourseSection s " +
           "WHERE s.course.id = :courseId " +
           "AND s.status = :status " +
           "ORDER BY s.sortOrder ASC, s.id ASC")
    List<SectionPublicProjection> findPublishedPublicSectionsByCourseId(
            @Param("courseId") Long courseId,
            @Param("status") com.japaneselearning.module_course.enums.CourseStatus status);
}
