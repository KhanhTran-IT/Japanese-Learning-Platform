package com.japaneselearning.module_course.service;

import com.japaneselearning.common.exception.AppException;
import com.japaneselearning.common.exception.ErrorCode;
import com.japaneselearning.module_course.dto.publics.CoursePublicRes;
import com.japaneselearning.module_course.entity.Course;
import com.japaneselearning.module_course.enums.CourseLevel;
import com.japaneselearning.module_course.enums.CourseStatus;
import com.japaneselearning.module_course.enums.CourseType;
import com.japaneselearning.module_course.repository.CourseRepository;
import com.japaneselearning.module_course.repository.CourseSectionRepository;
import com.japaneselearning.module_course.repository.LessonRepository;
import com.japaneselearning.module_enrollment.repository.CourseEnrollmentRepository;
import com.japaneselearning.module_learning.repository.LessonProgressRepository;
import com.japaneselearning.module_user.entity.User;
import com.japaneselearning.module_user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CoursePublicServiceImplTest {

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private CourseSectionRepository courseSectionRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CourseEnrollmentRepository enrollmentRepository;
    @Mock
    private LessonProgressRepository progressRepository;
    @Mock
    private DataSource dataSource;
    @Mock
    private Connection connection;
    @Mock
    private DatabaseMetaData metaData;

    @InjectMocks
    private CoursePublicServiceImpl coursePublicService;

    private Course sampleCourse;

    @BeforeEach
    void setUp() {
        User teacher = User.builder().id(9L).fullName("Yamada Sensei").build();
        sampleCourse = Course.builder()
                .id(100L)
                .title("N5 Grammar")
                .slug("n5-grammar")
                .level(CourseLevel.N5)
                .courseType(CourseType.FREE)
                .status(CourseStatus.PUBLISHED)
                .teacher(teacher)
                .build();
    }

    @Test
    @DisplayName("No keyword routes to B-Tree findPublishedCourses with deterministic id DESC tie-breaker")
    void getPublishedCourses_withoutKeyword_usesBTreeCatalogQueryAndDeterministicSort() {
        when(courseRepository.findPublishedCourses(any(), eq(true), eq(null), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleCourse)));

        Pageable unsortedWithNonIdSort = PageRequest.of(0, 12, Sort.by(Sort.Order.desc("totalStudents")));
        Page<CoursePublicRes> res = coursePublicService.getPublishedCourses("   ", null, null, unsortedWithNonIdSort);

        assertThat(res.getTotalElements()).isEqualTo(1);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(courseRepository).findPublishedCourses(any(), eq(true), eq(null), pageableCaptor.capture());
        verify(courseRepository, never()).searchPublishedCourses(any(), anyBoolean(), any(), any(), any());
        verify(courseRepository, never()).searchPublishedCoursesMariaDb(any(), anyBoolean(), any(), any(), any());

        Sort capturedSort = pageableCaptor.getValue().getSort();
        assertThat(capturedSort.getOrderFor("totalStudents")).isNotNull();
        assertThat(capturedSort.getOrderFor("id")).isNotNull();
        assertThat(capturedSort.getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    @DisplayName("MariaDB DataSource routes keyword search to searchPublishedCoursesMariaDb")
    void getPublishedCourses_onMariaDbWithKeyword_usesMariaDbFullTextSearch() throws Exception {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getMetaData()).thenReturn(metaData);
        when(metaData.getDatabaseProductName()).thenReturn("MariaDB");
        when(courseRepository.searchPublishedCoursesMariaDb(
                eq(List.of(CourseLevel.N5)), eq(false), eq(CourseType.FREE), eq("grammar"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleCourse)));

        Page<CoursePublicRes> res = coursePublicService.getPublishedCourses(
                "  grammar ", "n5", "free", PageRequest.of(0, 200));

        assertThat(res.getTotalElements()).isEqualTo(1);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(courseRepository).searchPublishedCoursesMariaDb(
                eq(List.of(CourseLevel.N5)), eq(false), eq(CourseType.FREE), eq("grammar"), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(100);
        assertThat(pageableCaptor.getValue().getSort().getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    @DisplayName("Invalid level or courseType throws INVALID_REQUEST")
    void getPublishedCourses_invalidFilters_throwAppException() {
        assertThatThrownBy(() -> coursePublicService.getPublishedCourses(null, "N9", null, PageRequest.of(0, 10)))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REQUEST);

        assertThatThrownBy(() -> coursePublicService.getPublishedCourses(null, null, "VIP", PageRequest.of(0, 10)))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REQUEST);
    }
}
