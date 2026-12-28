package com.learning.assessment.feature.assessment.controller;

import com.learning.assessment.common.response.ApiResponse;
import com.learning.assessment.feature.assessment.dto.CreateQuestionRequest;
import com.learning.assessment.feature.assessment.dto.QuestionResponse;
import com.learning.assessment.feature.assessment.dto.UpdateQuestionRequest;
import com.learning.assessment.feature.assessment.service.QuestionService;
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
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class QuestionController {

  private final QuestionService questionService;

  @PostMapping("/assessments/{id}/questions")
  public ResponseEntity<ApiResponse<QuestionResponse>> add(
      @PathVariable UUID id, @Valid @RequestBody CreateQuestionRequest request) {
    QuestionResponse question = questionService.add(id, request);
    return ResponseEntity.created(URI.create("/api/v1/questions/" + question.id()))
        .body(ApiResponse.of(question));
  }

  @PutMapping("/questions/{id}")
  public ApiResponse<QuestionResponse> update(
      @PathVariable UUID id, @Valid @RequestBody UpdateQuestionRequest request) {
    return ApiResponse.of(questionService.update(id, request));
  }

  @DeleteMapping("/questions/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID id) {
    questionService.delete(id);
  }
}
