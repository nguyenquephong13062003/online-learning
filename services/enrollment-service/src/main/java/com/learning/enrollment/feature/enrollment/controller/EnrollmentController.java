package com.learning.enrollment.feature.enrollment.controller;

import com.learning.enrollment.common.persistence.PageQuery;
import com.learning.enrollment.common.response.ApiResponse;
import com.learning.enrollment.feature.enrollment.dto.CreateEnrollmentRequest;
import com.learning.enrollment.feature.enrollment.dto.EnrollmentResponse;
import com.learning.enrollment.feature.enrollment.dto.EnrollmentResult;
import com.learning.enrollment.feature.enrollment.dto.EnrollmentSearchRequest;
import com.learning.enrollment.feature.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {

  private final EnrollmentService enrollmentService;

  /** 201 for a first enrollment, 200 when a cancelled one is continued. */
  @PostMapping
  public ResponseEntity<ApiResponse<EnrollmentResponse>> enroll(
      @Valid @RequestBody CreateEnrollmentRequest request) {
    EnrollmentResult result = enrollmentService.enroll(request);
    var body = ApiResponse.of(result.enrollment());
    return result.isNew()
        ? ResponseEntity.created(URI.create("/api/v1/enrollments/" + result.enrollment().id()))
            .body(body)
        : ResponseEntity.ok(body);
  }

  @GetMapping
  public ApiResponse<List<EnrollmentResponse>> search(
      @Valid EnrollmentSearchRequest request, @Valid PageQuery page) {
    return ApiResponse.of(enrollmentService.search(request, page));
  }

  @GetMapping("/{id}")
  public ApiResponse<EnrollmentResponse> getById(@PathVariable UUID id) {
    return ApiResponse.of(enrollmentService.getById(id));
  }

  @PostMapping("/{id}/cancel")
  public ApiResponse<EnrollmentResponse> cancel(@PathVariable UUID id) {
    return ApiResponse.of(enrollmentService.cancel(id));
  }
}
