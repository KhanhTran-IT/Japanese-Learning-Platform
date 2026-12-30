package com.japaneselearning.module_learning.controller;

import com.japaneselearning.common.response.ApiResponse;
import com.japaneselearning.module_learning.dto.LessonLearningRes;
import com.japaneselearning.module_learning.dto.ProgressUpdateReq;
import com.japaneselearning.module_learning.dto.LearningCurriculumRes;
import com.japaneselearning.module_learning.service.LearningService;
import com.japaneselearning.module_learning.service.LearningServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/lessons")
@RequiredArgsConstructor
@Validated
@Tag(name = "Lesson Learning & Progress", description = "APIs for student to learn lesson and track progress")
public class LearningController {

    private final LearningService learningService;

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get lesson details for learning", description = "Returns full lesson details including progress. Checks enrollment if lesson is not preview.")
    public ApiResponse<LessonLearningRes> getLessonDetail(@PathVariable Long id) {
        return ApiResponse.success("Lấy thông tin bài học thành công", learningService.getLessonDetail(id));
    }

    @PostMapping("/{id}/progress")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Update lesson progress", description = "Upserts lesson progress. watchedPercent is only updated if the new value is higher.")
    public ApiResponse<Void> updateProgress(@PathVariable Long id, @Valid @RequestBody ProgressUpdateReq req) {
        learningService.updateProgress(id, req);
        return ApiResponse.success("Cập nhật tiến độ thành công", null);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Complete a lesson", description = "Marks a lesson as fully completed and watched 100%. Idempotent.")
    public ApiResponse<Void> completeLesson(@PathVariable Long id) {
        learningService.completeLesson(id);
        return ApiResponse.success("Hoàn thành bài học thành công", null);
    }

    @GetMapping("/{id}/resources")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get lesson resources", description = "Get bounded resources for a specific lesson. Returns a bounded list by default, or a PageResponse when page/size are provided.")
    public ApiResponse<?> getLessonResources(
            @PathVariable Long id,
            @RequestParam(required = false) @Min(0) Integer page,
            @RequestParam(required = false) @Min(1) @Max(100) Integer size) {
        if (page != null || size != null) {
            int safePage = page != null ? page : 0;
            int safeSize = size != null ? size : LearningServiceImpl.DEFAULT_RESOURCE_PAGE_SIZE;
            return ApiResponse.success("Lấy tài liệu bài học thành công",
                    learningService.getLessonResources(id, safePage, safeSize));
        }
        return ApiResponse.success("Lấy tài liệu bài học thành công", learningService.getLessonResources(id));
    }

    @GetMapping("/{id}/curriculum")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get bounded course curriculum for learning", description = "Get a bounded page of course curriculum sections and lessons relative to the current lesson, with accurate previous/next lesson navigation.")
    public ApiResponse<LearningCurriculumRes> getLessonCurriculum(
            @PathVariable Long id,
            @RequestParam(required = false) @Min(0) Integer page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return ApiResponse.success("Lấy chương trình học thành công", learningService.getLessonCurriculum(id, page, size));
    }
}
