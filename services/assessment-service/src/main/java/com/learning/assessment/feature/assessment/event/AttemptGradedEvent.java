package com.learning.assessment.feature.assessment.event;

import com.learning.assessment.feature.assessment.entity.Attempt;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** The body of assessment.attempt.graded.v1; see contracts/events. */
public record AttemptGradedEvent(
    UUID messageId,
    Instant occurredAt,
    int schemaVersion,
    String traceId,
    String correlationId,
    UUID enrollmentId,
    UUID attemptId,
    UUID assessmentId,
    UUID courseId,
    String courseTitle,
    UUID studentId,
    int attemptNumber,
    BigDecimal score,
    boolean passed,
    Instant submittedAt) {

  private static final int SCHEMA_VERSION = 1;

  public static AttemptGradedEvent of(
      Attempt attempt, String courseTitle, String traceId, String correlationId) {
    return new AttemptGradedEvent(
        UUID.randomUUID(),
        attempt.getSubmittedAt(),
        SCHEMA_VERSION,
        traceId,
        correlationId,
        attempt.getEnrollmentId(),
        attempt.getId(),
        attempt.getAssessment().getId(),
        attempt.getAssessment().getCourseId(),
        courseTitle,
        attempt.getStudentId(),
        attempt.getAttemptNumber(),
        attempt.getScore(),
        attempt.isPassed(),
        attempt.getSubmittedAt());
  }
}
