package com.learning.assessment.feature.assessment.dto;

import java.util.UUID;

/** For students {@code correct} is null and therefore missing from the response. */
public record AttemptAnswerResponse(UUID questionId, UUID optionId, Boolean correct) {}
