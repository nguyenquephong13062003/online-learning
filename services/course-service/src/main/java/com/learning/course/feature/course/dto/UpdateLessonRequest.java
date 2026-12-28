package com.learning.course.feature.course.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

@LessonBody.Required
public record UpdateLessonRequest(
    @NotBlank @Size(max = 200) String title,
    @Size(max = 50_000) String content,
    @Size(min = 1, max = 500) @URL(protocol = "https") String videoUrl,
    @NotNull @Min(1) @Max(10_000) Integer sortOrder,
    @NotNull @PositiveOrZero Long version)
    implements LessonBody {}
