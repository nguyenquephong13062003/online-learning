package com.learning.assessment.feature.assessment.dto;

import com.learning.assessment.feature.assessment.entity.AssessmentStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssessmentResponse(
    UUID id,
    UUID courseId,
    String title,
    AssessmentStatus status,
    int passScore,
    int maxAttempts,
    Instant publishedAt,
    List<QuestionResponse> questions,
    AssessmentResultResponse myResult,
    long version) {}
