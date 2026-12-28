package com.learning.assessment.feature.assessment.dto;

import java.util.UUID;

public record AttemptSearchRequest(
    UUID assessmentId, UUID courseId, UUID studentId, Boolean passed) {}
