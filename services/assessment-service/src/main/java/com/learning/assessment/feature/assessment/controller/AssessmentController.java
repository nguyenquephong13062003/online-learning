package com.learning.assessment.feature.assessment.controller;

import com.learning.assessment.common.persistence.PageQuery;
import com.learning.assessment.common.response.ApiResponse;
import com.learning.assessment.feature.assessment.dto.AssessmentResponse;
import com.learning.assessment.feature.assessment.dto.AssessmentSearchRequest;
import com.learning.assessment.feature.assessment.dto.AssessmentSummaryResponse;
import com.learning.assessment.feature.assessment.dto.CreateAssessmentRequest;
import com.learning.assessment.feature.assessment.dto.UpdateAssessmentRequest;
import com.learning.assessment.feature.assessment.service.AssessmentService;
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
@RequestMapping("/api/v1/assessments")
@RequiredArgsConstructor
public class AssessmentController {

  private final AssessmentService assessmentService;

  @PostMapping
  public ResponseEntity<ApiResponse<AssessmentResponse>> create(
      @Valid @RequestBody CreateAssessmentRequest request) {
    AssessmentResponse assessment = assessmentService.create(request);
    return ResponseEntity.created(URI.create("/api/v1/assessments/" + assessment.id()))
        .body(ApiResponse.of(assessment));
  }

  @GetMapping
  public ApiResponse<List<AssessmentSummaryResponse>> search(
      @Valid AssessmentSearchRequest request, @Valid PageQuery page) {
    return ApiResponse.of(assessmentService.search(request, page));
  }

  @GetMapping("/{id}")
  public ApiResponse<AssessmentResponse> getById(@PathVariable UUID id) {
    return ApiResponse.of(assessmentService.getById(id));
  }

  @PutMapping("/{id}")
  public ApiResponse<AssessmentResponse> update(
      @PathVariable UUID id, @Valid @RequestBody UpdateAssessmentRequest request) {
    return ApiResponse.of(assessmentService.update(id, request));
  }

  @PostMapping("/{id}/publish")
  public ApiResponse<AssessmentResponse> publish(@PathVariable UUID id) {
    return ApiResponse.of(assessmentService.publish(id));
  }
}
