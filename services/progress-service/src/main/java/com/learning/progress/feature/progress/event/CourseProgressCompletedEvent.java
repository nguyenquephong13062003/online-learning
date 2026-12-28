package com.learning.progress.feature.progress.event;

import com.learning.progress.feature.progress.entity.CourseProgress;
import java.time.Instant;
import java.util.UUID;

/** The body of progress.course-progress.completed.v1; see contracts/events. */
public record CourseProgressCompletedEvent(
    UUID messageId,
    Instant occurredAt,
    int schemaVersion,
    String traceId,
    String correlationId,
    UUID enrollmentId,
    UUID courseId,
    UUID studentId,
    Instant completedAt) {

  private static final int SCHEMA_VERSION = 1;

  public static CourseProgressCompletedEvent of(
      CourseProgress progress, String traceId, String correlationId) {
    return new CourseProgressCompletedEvent(
        UUID.randomUUID(),
        progress.getCompletedAt(),
        SCHEMA_VERSION,
        traceId,
        correlationId,
        progress.getEnrollmentId(),
        progress.getCourseId(),
        progress.getStudentId(),
        progress.getCompletedAt());
  }
}
