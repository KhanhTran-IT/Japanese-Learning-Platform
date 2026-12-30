package com.japaneselearning.module_course.repository;

import com.japaneselearning.module_course.entity.LessonResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LessonResourceRepository extends JpaRepository<LessonResource, Long> {

    @Query("SELECT r FROM LessonResource r WHERE r.lesson.id = :lessonId ORDER BY r.sortOrder ASC, r.id ASC")
    List<LessonResource> findByLessonIdOrderBySortOrderAsc(@Param("lessonId") Long lessonId);

    @Query(
            value = "SELECT r FROM LessonResource r WHERE r.lesson.id = :lessonId ORDER BY r.sortOrder ASC, r.id ASC",
            countQuery = "SELECT COUNT(r.id) FROM LessonResource r WHERE r.lesson.id = :lessonId"
    )
    Page<LessonResource> findPageByLessonId(@Param("lessonId") Long lessonId, Pageable pageable);
}
