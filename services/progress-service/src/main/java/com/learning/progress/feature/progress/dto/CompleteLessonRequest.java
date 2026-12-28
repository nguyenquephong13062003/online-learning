package com.learning.progress.feature.progress.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CompleteLessonRequest(@NotNull UUID lessonId) {}
