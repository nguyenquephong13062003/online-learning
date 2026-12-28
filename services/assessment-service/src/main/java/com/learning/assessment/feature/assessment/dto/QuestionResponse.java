package com.learning.assessment.feature.assessment.dto;

import java.util.List;
import java.util.UUID;

public record QuestionResponse(
    UUID id, String content, int sortOrder, List<QuestionOptionResponse> options, long version) {}
