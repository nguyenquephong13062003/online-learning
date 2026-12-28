package com.learning.assessment.feature.assessment.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AttemptAnswerRequest(@NotNull UUID questionId, @NotNull UUID optionId) {}
