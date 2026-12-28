package com.learning.assessment.feature.assessment.dto;

import com.learning.assessment.feature.assessment.entity.AssessmentStatus;
import java.util.UUID;

public record AssessmentSearchRequest(UUID courseId, AssessmentStatus status) {}
