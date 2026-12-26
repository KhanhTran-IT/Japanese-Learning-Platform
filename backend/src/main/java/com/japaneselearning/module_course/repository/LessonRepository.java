package com.japaneselearning.module_course.repository;

import com.japaneselearning.module_course.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findByCourseIdOrderBySortOrderAsc(Long courseId);
    @Query("SELECT l FROM Lesson l WHERE l.section.id = :sectionId ORDER BY l.sortOrder ASC, l.id ASC")
    List<Lesson> findBySectionIdOrderBySortOrderAsc(@org.springframework.data.repository.query.Param("sectionId") Long sectionId);
    Optional<Lesson> findByCourseIdAndSlug(Long courseId, String slug);
    boolean existsByCourseIdAndSlug(Long courseId, String slug);
    long countByCourseId(Long courseId);

    @Query("SELECT CASE WHEN COUNT(l) > 0 THEN true ELSE false END FROM Lesson l " +
           "WHERE l.course.id = :courseId " +
           "AND l.status = com.japaneselearning.module_course.enums.CourseStatus.PUBLISHED " +
           "AND l.section.status = com.japaneselearning.module_course.enums.CourseStatus.PUBLISHED")
    boolean hasPublishedLessonsInPublishedSections(@org.springframework.data.repository.query.Param("courseId") Long courseId);

    @Query("SELECT l FROM Lesson l WHERE l.course.id = :courseId " +
           "AND l.status = :lessonStatus " +
           "AND l.section.status = :sectionStatus " +
           "ORDER BY l.sortOrder ASC")
    List<Lesson> findByCourseIdAndStatusAndSectionStatusOrderBySortOrderAsc(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus);

    /**
     * Lightweight projection for curriculum lesson assembly, avoiding loading LONGTEXT content.
     */
    interface LessonCurriculumProjection {
        Long getId();
        Long getSectionId();
        String getSectionTitle();
        Integer getSectionSortOrder();
        String getTitle();
        Integer getSortOrder();
        Integer getDurationMinutes();
        Boolean getIsPreview();
    }

    @Query("SELECT l.id AS id, l.section.id AS sectionId, l.section.title AS sectionTitle, " +
           "l.section.sortOrder AS sectionSortOrder, l.title AS title, " +
           "l.sortOrder AS sortOrder, l.durationMinutes AS durationMinutes, l.isPreview AS isPreview " +
           "FROM Lesson l " +
           "WHERE l.course.id = :courseId " +
           "AND l.status = :lessonStatus " +
           "AND l.section.status = :sectionStatus " +
           "ORDER BY l.section.sortOrder ASC, l.section.id ASC, l.sortOrder ASC, l.id ASC")
    List<LessonCurriculumProjection> findPublishedCurriculumLessonsByCourseId(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus);

    @Query(
            value = "SELECT l.id AS id, l.section.id AS sectionId, l.section.title AS sectionTitle, " +
                    "l.section.sortOrder AS sectionSortOrder, l.title AS title, " +
                    "l.sortOrder AS sortOrder, l.durationMinutes AS durationMinutes, l.isPreview AS isPreview " +
                    "FROM Lesson l " +
                    "WHERE l.course.id = :courseId " +
                    "AND l.status = :lessonStatus " +
                    "AND l.section.status = :sectionStatus " +
                    "ORDER BY l.section.sortOrder ASC, l.section.id ASC, l.sortOrder ASC, l.id ASC",
            countQuery = "SELECT COUNT(l.id) FROM Lesson l " +
                         "WHERE l.course.id = :courseId " +
                         "AND l.status = :lessonStatus " +
                         "AND l.section.status = :sectionStatus"
    )
    org.springframework.data.domain.Page<LessonCurriculumProjection> findPublishedCurriculumLessonPageByCourseId(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus,
            org.springframework.data.domain.Pageable pageable);

    @Query("SELECT l.id FROM Lesson l " +
           "WHERE l.course.id = :courseId " +
           "AND l.status = :lessonStatus " +
           "AND l.section.status = :sectionStatus " +
           "AND (l.section.sortOrder < :sectionSortOrder " +
           "OR (l.section.sortOrder = :sectionSortOrder AND l.section.id < :sectionId) " +
           "OR (l.section.sortOrder = :sectionSortOrder AND l.section.id = :sectionId AND l.sortOrder < :lessonSortOrder) " +
           "OR (l.section.sortOrder = :sectionSortOrder AND l.section.id = :sectionId AND l.sortOrder = :lessonSortOrder AND l.id < :lessonId)) " +
           "ORDER BY l.section.sortOrder DESC, l.section.id DESC, l.sortOrder DESC, l.id DESC")
    List<Long> findPreviousPublishedLessonIds(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus,
            @org.springframework.data.repository.query.Param("sectionSortOrder") Integer sectionSortOrder,
            @org.springframework.data.repository.query.Param("sectionId") Long sectionId,
            @org.springframework.data.repository.query.Param("lessonSortOrder") Integer lessonSortOrder,
            @org.springframework.data.repository.query.Param("lessonId") Long lessonId,
            org.springframework.data.domain.Pageable pageable);

    @Query("SELECT l.id FROM Lesson l " +
           "WHERE l.course.id = :courseId " +
           "AND l.status = :lessonStatus " +
           "AND l.section.status = :sectionStatus " +
           "AND (l.section.sortOrder > :sectionSortOrder " +
           "OR (l.section.sortOrder = :sectionSortOrder AND l.section.id > :sectionId) " +
           "OR (l.section.sortOrder = :sectionSortOrder AND l.section.id = :sectionId AND l.sortOrder > :lessonSortOrder) " +
           "OR (l.section.sortOrder = :sectionSortOrder AND l.section.id = :sectionId AND l.sortOrder = :lessonSortOrder AND l.id > :lessonId)) " +
           "ORDER BY l.section.sortOrder ASC, l.section.id ASC, l.sortOrder ASC, l.id ASC")
    List<Long> findNextPublishedLessonIds(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus,
            @org.springframework.data.repository.query.Param("sectionSortOrder") Integer sectionSortOrder,
            @org.springframework.data.repository.query.Param("sectionId") Long sectionId,
            @org.springframework.data.repository.query.Param("lessonSortOrder") Integer lessonSortOrder,
            @org.springframework.data.repository.query.Param("lessonId") Long lessonId,
            org.springframework.data.domain.Pageable pageable);

    @Query("SELECT COUNT(l.id) FROM Lesson l " +
           "WHERE l.course.id = :courseId " +
           "AND l.status = :lessonStatus " +
           "AND l.section.status = :sectionStatus " +
           "AND (l.section.sortOrder < :sectionSortOrder " +
           "OR (l.section.sortOrder = :sectionSortOrder AND l.section.id < :sectionId) " +
           "OR (l.section.sortOrder = :sectionSortOrder AND l.section.id = :sectionId AND l.sortOrder < :lessonSortOrder) " +
           "OR (l.section.sortOrder = :sectionSortOrder AND l.section.id = :sectionId AND l.sortOrder = :lessonSortOrder AND l.id < :lessonId))")
    long countPublishedLessonsBefore(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus,
            @org.springframework.data.repository.query.Param("sectionSortOrder") Integer sectionSortOrder,
            @org.springframework.data.repository.query.Param("sectionId") Long sectionId,
            @org.springframework.data.repository.query.Param("lessonSortOrder") Integer lessonSortOrder,
            @org.springframework.data.repository.query.Param("lessonId") Long lessonId);

    /**
     * Metadata-only projection for public course detail and curriculum listing.
     * Deliberately excludes LONGTEXT content and media URLs so non-preview payloads are never fetched.
     */
    interface LessonPublicMetadataProjection {
        Long getId();
        Long getSectionId();
        String getTitle();
        String getSlug();
        Boolean getIsPreview();
        Integer getSortOrder();
        Integer getDurationMinutes();
    }

    /**
     * Lightweight projection fetching content and videoUrl exclusively for previewable lessons.
     */
    interface LessonPreviewPayloadProjection {
        Long getId();
        String getContent();
        String getVideoUrl();
    }

    @Query("SELECT l.id AS id, l.section.id AS sectionId, l.title AS title, l.slug AS slug, " +
           "l.isPreview AS isPreview, l.sortOrder AS sortOrder, l.durationMinutes AS durationMinutes " +
           "FROM Lesson l " +
           "WHERE l.course.id = :courseId " +
           "AND l.status = :lessonStatus " +
           "AND l.section.status = :sectionStatus " +
           "ORDER BY l.section.sortOrder ASC, l.section.id ASC, l.sortOrder ASC, l.id ASC")
    List<LessonPublicMetadataProjection> findPublishedPublicLessonMetadataByCourseId(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus);

    @Query(
            value = "SELECT l.id AS id, l.section.id AS sectionId, l.title AS title, l.slug AS slug, " +
                    "l.isPreview AS isPreview, l.sortOrder AS sortOrder, l.durationMinutes AS durationMinutes " +
                    "FROM Lesson l " +
                    "WHERE l.course.id = :courseId " +
                    "AND l.status = :lessonStatus " +
                    "AND l.section.status = :sectionStatus " +
                    "ORDER BY l.section.sortOrder ASC, l.section.id ASC, l.sortOrder ASC, l.id ASC",
            countQuery = "SELECT COUNT(l.id) FROM Lesson l " +
                         "WHERE l.course.id = :courseId " +
                         "AND l.status = :lessonStatus " +
                         "AND l.section.status = :sectionStatus"
    )
    org.springframework.data.domain.Page<LessonPublicMetadataProjection> findPublishedPublicLessonMetadataPageByCourseId(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus,
            org.springframework.data.domain.Pageable pageable);

    @Query("SELECT l.section.id, COUNT(l.id) " +
           "FROM Lesson l " +
           "WHERE l.course.id = :courseId " +
           "AND l.status = :lessonStatus " +
           "AND l.section.status = :sectionStatus " +
           "GROUP BY l.section.id")
    List<Object[]> countPublishedLessonsBySectionForCourse(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus);

    @Query("SELECT l.id AS id, l.content AS content, l.videoUrl AS videoUrl " +
           "FROM Lesson l " +
           "WHERE l.course.id = :courseId " +
           "AND l.status = :lessonStatus " +
           "AND l.section.status = :sectionStatus " +
           "AND l.isPreview = true")
    List<LessonPreviewPayloadProjection> findPublishedPreviewPayloadsByCourseId(
            @org.springframework.data.repository.query.Param("courseId") Long courseId,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus);

    @Query("SELECT l.id AS id, l.content AS content, l.videoUrl AS videoUrl " +
           "FROM Lesson l " +
           "WHERE l.id IN :lessonIds " +
           "AND l.status = :lessonStatus " +
           "AND l.section.status = :sectionStatus " +
           "AND l.isPreview = true")
    List<LessonPreviewPayloadProjection> findPublishedPreviewPayloadsByLessonIds(
            @org.springframework.data.repository.query.Param("lessonIds") java.util.Collection<Long> lessonIds,
            @org.springframework.data.repository.query.Param("lessonStatus") com.japaneselearning.module_course.enums.CourseStatus lessonStatus,
            @org.springframework.data.repository.query.Param("sectionStatus") com.japaneselearning.module_course.enums.CourseStatus sectionStatus);

    @EntityGraph(attributePaths = {"section.course.teacher"})
    Optional<Lesson> findById(Long id);

    @EntityGraph(attributePaths = {"section.course.teacher"})
    @Query("SELECT l FROM Lesson l WHERE l.id = :id " +
           "AND l.status = com.japaneselearning.module_course.enums.CourseStatus.PUBLISHED " +
           "AND l.section.status = com.japaneselearning.module_course.enums.CourseStatus.PUBLISHED " +
           "AND l.course.status = com.japaneselearning.module_course.enums.CourseStatus.PUBLISHED")
    Optional<Lesson> findPublishedById(@org.springframework.data.repository.query.Param("id") Long id);

    @Query("SELECT MAX(l.sortOrder) FROM Lesson l WHERE l.section.id = :sectionId")
    Optional<Integer> findMaxSortOrderBySectionId(@org.springframework.data.repository.query.Param("sectionId") Long sectionId);

    interface CourseTotals {
        Long getTotalLessons();
        Long getTotalDurationMinutes();
    }

    @Query("SELECT COUNT(l) as totalLessons, COALESCE(SUM(l.durationMinutes), 0) as totalDurationMinutes " +
           "FROM Lesson l WHERE l.course.id = :courseId")
    CourseTotals getCourseTotals(@org.springframework.data.repository.query.Param("courseId") Long courseId);
}
