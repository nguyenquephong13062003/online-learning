package com.learning.course.feature.course.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateChapterRequest(
    @NotBlank @Size(max = 200) String title, @NotNull @Min(1) @Max(10_000) Integer sortOrder) {}
