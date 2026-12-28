package com.learning.assessment.feature.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateQuestionRequest(
    @NotBlank @Size(max = 2000) String content,
    @NotNull @Min(1) @Max(10_000) Integer sortOrder,
    @NotNull @Size(min = 2, max = 6) @OneCorrectOption
        List<@NotNull @Valid QuestionOptionRequest> options,
    @NotNull @PositiveOrZero Long version) {}
