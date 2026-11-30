package com.japaneselearning.module_course.repository;

import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CourseRepositoryCustom {

    Page<Course> searchPublishedCoursesMariaDb(
            List<CourseLevel> levels,
            boolean levelsEmpty,
            CourseType courseType,
            String keyword,
            Pageable pageable);
}
