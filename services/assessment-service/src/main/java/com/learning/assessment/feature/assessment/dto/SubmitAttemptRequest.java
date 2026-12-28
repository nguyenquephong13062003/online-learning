package com.learning.assessment.feature.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SubmitAttemptRequest(
    @NotNull @Size(min = 1, max = 100) List<@NotNull @Valid AttemptAnswerRequest> answers) {}
