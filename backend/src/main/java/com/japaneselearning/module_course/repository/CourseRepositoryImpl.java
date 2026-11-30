package com.japaneselearning.module_course.repository;

import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class CourseRepositoryImpl implements CourseRepositoryCustom {

    private static final Map<String, String> SORT_COLUMN_MAP = Map.ofEntries(
            Map.entry("id", "c.id"),
            Map.entry("createdAt", "c.created_at"),
            Map.entry("updatedAt", "c.updated_at"),
            Map.entry("title", "c.title"),
            Map.entry("salePrice", "c.sale_price"),
            Map.entry("originalPrice", "c.original_price"),
            Map.entry("averageRating", "c.average_rating"),
            Map.entry("totalStudents", "c.total_students"),
            Map.entry("totalLessons", "c.total_lessons"),
            Map.entry("totalDurationMinutes", "c.total_duration_minutes")
    );

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<Course> searchPublishedCoursesMariaDb(
            List<CourseLevel> levels,
            boolean levelsEmpty,
            CourseType courseType,
            String keyword,
            Pageable pageable) {

        StringBuilder where = new StringBuilder("WHERE c.status = 'PUBLISHED' ");
        Map<String, Object> params = new HashMap<>();

        if (!levelsEmpty && levels != null && !levels.isEmpty()) {
            where.append("AND c.level IN (:levels) ");
            params.put("levels", levels.stream().map(Enum::name).toList());
        }

        if (courseType != null) {
            where.append("AND c.course_type = :courseType ");
            params.put("courseType", courseType.name());
        }

        CourseSearchQueryHelper.ParsedSearch parsed = CourseSearchQueryHelper.parse(keyword);
        if (parsed.hasFullTextQuery()) {
            where.append("AND (MATCH(c.title, c.short_description, c.description) AGAINST(:ftQuery IN BOOLEAN MODE) ")
                 .append("OR EXISTS (SELECT 1 FROM lessons l WHERE l.course_id = c.id AND l.status = 'PUBLISHED' ")
                 .append("AND MATCH(l.title, l.content) AGAINST(:ftQuery IN BOOLEAN MODE))) ");
            params.put("ftQuery", parsed.booleanFullTextQuery());
        }

        if (parsed.hasFallbackTerms()) {
            for (int i = 0; i < parsed.fallbackTerms().size(); i++) {
                String paramName = "term" + i;
                String pattern = "%" + escapeLike(parsed.fallbackTerms().get(i)) + "%";
                where.append("AND (c.title LIKE :").append(paramName).append(" ESCAPE '\\\\' ")
                     .append("OR c.short_description LIKE :").append(paramName).append(" ESCAPE '\\\\' ")
                     .append("OR c.description LIKE :").append(paramName).append(" ESCAPE '\\\\' ")
                     .append("OR EXISTS (SELECT 1 FROM lessons l WHERE l.course_id = c.id AND l.status = 'PUBLISHED' ")
                     .append("AND (l.title LIKE :").append(paramName).append(" ESCAPE '\\\\' ")
                     .append("OR l.content LIKE :").append(paramName).append(" ESCAPE '\\\\'))) ");
                params.put(paramName, pattern);
            }
        }

        Query countQuery = entityManager.createNativeQuery("SELECT COUNT(*) FROM courses c " + where);
        params.forEach(countQuery::setParameter);
        long total = ((Number) countQuery.getSingleResult()).longValue();

        if (total == 0L) {
            return new PageImpl<>(List.of(), pageable, 0L);
        }

        String orderBy = buildOrderByClause(pageable.getSort());
        String idSql = "SELECT c.id FROM courses c " + where + orderBy;
        Query idQuery = entityManager.createNativeQuery(idSql);
        params.forEach(idQuery::setParameter);
        idQuery.setFirstResult((int) pageable.getOffset());
        idQuery.setMaxResults(pageable.getPageSize());

        @SuppressWarnings("unchecked")
        List<Number> rawIds = idQuery.getResultList();
        if (rawIds.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, total);
        }

        List<Long> orderedIds = rawIds.stream().map(Number::longValue).toList();
        List<Course> hydrated = entityManager.createQuery(
                        "SELECT c FROM Course c JOIN FETCH c.teacher WHERE c.id IN :ids",
                        Course.class)
                .setParameter("ids", orderedIds)
                .getResultList();

        Map<Long, Course> byId = new HashMap<>(hydrated.size());
        for (Course course : hydrated) {
            byId.put(course.getId(), course);
        }

        List<Course> orderedCourses = new ArrayList<>(orderedIds.size());
        for (Long id : orderedIds) {
            Course course = byId.get(id);
            if (course != null) {
                orderedCourses.add(course);
            }
        }

        return new PageImpl<>(orderedCourses, pageable, total);
    }

    private String buildOrderByClause(Sort sort) {
        List<String> clauses = new ArrayList<>();
        boolean hasIdSort = false;

        if (sort != null && sort.isSorted()) {
            for (Sort.Order order : sort) {
                String col = SORT_COLUMN_MAP.get(order.getProperty());
                if (col != null) {
                    if ("c.id".equals(col)) {
                        hasIdSort = true;
                    }
                    clauses.add(col + (order.isAscending() ? " ASC" : " DESC"));
                }
            }
        }

        if (!hasIdSort) {
            clauses.add("c.id DESC");
        }

        return "ORDER BY " + String.join(", ", clauses);
    }

    private String escapeLike(String input) {
        return input
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
