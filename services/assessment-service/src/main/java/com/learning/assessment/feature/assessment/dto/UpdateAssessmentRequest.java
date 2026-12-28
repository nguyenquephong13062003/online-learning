package com.learning.assessment.feature.assessment.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateAssessmentRequest(
    @NotBlank @Size(max = 200) String title,
    @NotNull @Min(1) @Max(100) Integer passScore,
    @NotNull @Min(1) @Max(10) Integer maxAttempts,
    @NotNull @PositiveOrZero Long version) {}
