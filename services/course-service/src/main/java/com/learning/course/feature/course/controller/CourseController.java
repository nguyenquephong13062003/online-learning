package com.learning.course.feature.course.controller;

import com.learning.course.common.persistence.PageQuery;
import com.learning.course.common.response.ApiResponse;
import com.learning.course.feature.course.dto.ChapterResponse;
import com.learning.course.feature.course.dto.CourseResponse;
import com.learning.course.feature.course.dto.CourseSearchRequest;
import com.learning.course.feature.course.dto.CourseSummaryResponse;
import com.learning.course.feature.course.dto.CreateChapterRequest;
import com.learning.course.feature.course.dto.CreateCourseRequest;
import com.learning.course.feature.course.dto.UpdateCourseRequest;
import com.learning.course.feature.course.service.ChapterService;
import com.learning.course.feature.course.service.CourseService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

  private final CourseService courseService;
  private final ChapterService chapterService;

  @GetMapping
  public ApiResponse<List<CourseSummaryResponse>> search(
      @Valid CourseSearchRequest request, @Valid PageQuery page) {
    return ApiResponse.of(courseService.search(request, page));
  }

  @GetMapping("/{id}")
  public ApiResponse<CourseResponse> getById(@PathVariable UUID id) {
    return ApiResponse.of(courseService.getById(id));
  }

  @PostMapping
  public ResponseEntity<ApiResponse<CourseResponse>> create(
      @Valid @RequestBody CreateCourseRequest request) {
    CourseResponse course = courseService.create(request);
    return ResponseEntity.created(URI.create("/api/v1/courses/" + course.id()))
        .body(ApiResponse.of(course));
  }

  @PutMapping("/{id}")
  public ApiResponse<CourseResponse> update(
      @PathVariable UUID id, @Valid @RequestBody UpdateCourseRequest request) {
    return ApiResponse.of(courseService.update(id, request));
  }

  @PostMapping("/{id}/publish")
  public ApiResponse<CourseResponse> publish(@PathVariable UUID id) {
    return ApiResponse.of(courseService.publish(id));
  }

  @PostMapping("/{id}/archive")
  public ApiResponse<CourseResponse> archive(@PathVariable UUID id) {
    return ApiResponse.of(courseService.archive(id));
  }

  @PostMapping("/{id}/chapters")
  public ResponseEntity<ApiResponse<ChapterResponse>> addChapter(
      @PathVariable UUID id, @Valid @RequestBody CreateChapterRequest request) {
    ChapterResponse chapter = chapterService.add(id, request);
    return ResponseEntity.created(URI.create("/api/v1/chapters/" + chapter.id()))
        .body(ApiResponse.of(chapter));
  }
}
