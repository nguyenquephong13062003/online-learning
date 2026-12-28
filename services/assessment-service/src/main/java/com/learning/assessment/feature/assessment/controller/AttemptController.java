package com.learning.assessment.feature.assessment.controller;

import com.learning.assessment.common.persistence.PageQuery;
import com.learning.assessment.common.response.ApiResponse;
import com.learning.assessment.feature.assessment.dto.AttemptResponse;
import com.learning.assessment.feature.assessment.dto.AttemptSearchRequest;
import com.learning.assessment.feature.assessment.dto.AttemptSummaryResponse;
import com.learning.assessment.feature.assessment.dto.SubmitAttemptRequest;
import com.learning.assessment.feature.assessment.service.AttemptService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AttemptController {

  private final AttemptService attemptService;

  @PostMapping("/assessments/{id}/attempts")
  public ResponseEntity<ApiResponse<AttemptResponse>> submit(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
      @Valid @RequestBody SubmitAttemptRequest request) {
    AttemptResponse attempt = attemptService.submit(id, idempotencyKey, request);
    return ResponseEntity.created(URI.create("/api/v1/attempts/" + attempt.id()))
        .body(ApiResponse.of(attempt));
  }

  @GetMapping("/attempts")
  public ApiResponse<List<AttemptSummaryResponse>> search(
      @Valid AttemptSearchRequest request, @Valid PageQuery page) {
    return ApiResponse.of(attemptService.search(request, page));
  }

  @GetMapping("/attempts/{id}")
  public ApiResponse<AttemptResponse> getById(@PathVariable UUID id) {
    return ApiResponse.of(attemptService.getById(id));
  }
}
