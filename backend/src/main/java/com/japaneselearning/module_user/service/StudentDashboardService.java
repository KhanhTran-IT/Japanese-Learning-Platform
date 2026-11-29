package com.japaneselearning.module_user.service;

import com.japaneselearning.common.response.PageResponse;
import com.japaneselearning.module_learning.dto.MyCourseRes;
import com.japaneselearning.module_learning.dto.MyProgressOverviewRes;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface StudentDashboardService {
    List<MyCourseRes> getMyCourses();
    PageResponse<MyCourseRes> getMyCourses(Pageable pageable);
    MyProgressOverviewRes getMyProgressOverview();
}
