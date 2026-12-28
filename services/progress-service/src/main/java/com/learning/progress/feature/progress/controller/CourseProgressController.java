package com.learning.progress.feature.progress.controller;

import com.learning.progress.common.persistence.PageQuery;
import com.learning.progress.common.response.ApiResponse;
import com.learning.progress.feature.progress.dto.CompleteLessonRequest;
import com.learning.progress.feature.progress.dto.CourseProgressResponse;
import com.learning.progress.feature.progress.dto.CourseProgressSearchRequest;
import com.learning.progress.feature.progress.dto.CourseProgressSummaryResponse;
import com.learning.progress.feature.progress.service.CourseProgressService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/course-progress")
@RequiredArgsConstructor
public class CourseProgressController {

  private final CourseProgressService courseProgressService;

  @GetMapping
  public ApiResponse<List<CourseProgressSummaryResponse>> search(
      @Valid CourseProgressSearchRequest request, @Valid PageQuery page) {
    return ApiResponse.of(courseProgressService.search(request, page));
  }

  @GetMapping("/{enrollmentId}")
  public ApiResponse<CourseProgressResponse> getByEnrollment(@PathVariable UUID enrollmentId) {
    return ApiResponse.of(courseProgressService.getByEnrollment(enrollmentId));
  }

  @PostMapping("/{enrollmentId}/complete-lesson")
  public ApiResponse<CourseProgressResponse> completeLesson(
      @PathVariable UUID enrollmentId, @Valid @RequestBody CompleteLessonRequest request) {
    return ApiResponse.of(courseProgressService.completeLesson(enrollmentId, request));
  }
}
