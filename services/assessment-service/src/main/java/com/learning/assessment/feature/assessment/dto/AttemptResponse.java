package com.learning.assessment.feature.assessment.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AttemptResponse(
    UUID id,
    UUID assessmentId,
    UUID courseId,
    UUID studentId,
    String studentName,
    int attemptNumber,
    BigDecimal score,
    int correctCount,
    int totalQuestions,
    int passScore,
    boolean passed,
    Instant submittedAt,
    List<AttemptAnswerResponse> answers) {}
