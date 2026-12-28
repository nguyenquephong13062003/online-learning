package com.learning.assessment.feature.assessment.dto;

import java.util.UUID;

/** For students {@code correct} is null and therefore missing from the response. */
public record QuestionOptionResponse(UUID id, String content, Boolean correct) {}
