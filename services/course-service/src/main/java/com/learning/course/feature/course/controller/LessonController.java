package com.learning.course.feature.course.controller;

import com.learning.course.common.response.ApiResponse;
import com.learning.course.feature.course.dto.LessonResponse;
import com.learning.course.feature.course.dto.UpdateLessonRequest;
import com.learning.course.feature.course.service.LessonService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lessons")
@RequiredArgsConstructor
public class LessonController {

  private final LessonService lessonService;

  @GetMapping("/{id}")
  public ApiResponse<LessonResponse> getById(@PathVariable UUID id) {
    return ApiResponse.of(lessonService.getById(id));
  }

  @PutMapping("/{id}")
  public ApiResponse<LessonResponse> update(
      @PathVariable UUID id, @Valid @RequestBody UpdateLessonRequest request) {
    return ApiResponse.of(lessonService.update(id, request));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID id) {
    lessonService.delete(id);
  }
}
