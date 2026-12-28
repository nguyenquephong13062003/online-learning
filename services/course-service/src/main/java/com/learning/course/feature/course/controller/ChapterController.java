package com.learning.course.feature.course.controller;

import com.learning.course.common.response.ApiResponse;
import com.learning.course.feature.course.dto.ChapterResponse;
import com.learning.course.feature.course.dto.CreateLessonRequest;
import com.learning.course.feature.course.dto.LessonResponse;
import com.learning.course.feature.course.dto.UpdateChapterRequest;
import com.learning.course.feature.course.service.ChapterService;
import com.learning.course.feature.course.service.LessonService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chapters")
@RequiredArgsConstructor
public class ChapterController {

  private final ChapterService chapterService;
  private final LessonService lessonService;

  @PutMapping("/{id}")
  public ApiResponse<ChapterResponse> update(
      @PathVariable UUID id, @Valid @RequestBody UpdateChapterRequest request) {
    return ApiResponse.of(chapterService.update(id, request));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID id) {
    chapterService.delete(id);
  }

  @PostMapping("/{id}/lessons")
  public ResponseEntity<ApiResponse<LessonResponse>> addLesson(
      @PathVariable UUID id, @Valid @RequestBody CreateLessonRequest request) {
    LessonResponse lesson = lessonService.add(id, request);
    return ResponseEntity.created(URI.create("/api/v1/lessons/" + lesson.id()))
        .body(ApiResponse.of(lesson));
  }
}
