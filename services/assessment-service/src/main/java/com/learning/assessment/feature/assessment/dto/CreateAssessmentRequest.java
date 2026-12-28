package com.learning.assessment.feature.assessment.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateAssessmentRequest(
    @NotNull UUID courseId,
    @NotBlank @Size(max = 200) String title,
    @Min(1) @Max(100) Integer passScore,
    @Min(1) @Max(10) Integer maxAttempts) {}
