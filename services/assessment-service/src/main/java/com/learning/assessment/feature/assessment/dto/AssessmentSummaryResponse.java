package com.learning.assessment.feature.assessment.dto;

import com.learning.assessment.feature.assessment.entity.AssessmentStatus;
import java.util.UUID;

public record AssessmentSummaryResponse(
    UUID id,
    UUID courseId,
    String title,
    AssessmentStatus status,
    int passScore,
    int maxAttempts,
    long questionCount) {}
