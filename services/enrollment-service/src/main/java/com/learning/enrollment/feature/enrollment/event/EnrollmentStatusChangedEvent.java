package com.learning.enrollment.feature.enrollment.event;

import com.learning.enrollment.feature.enrollment.entity.Enrollment;
import com.learning.enrollment.feature.enrollment.entity.EnrollmentStatus;
import java.time.Instant;
import java.util.UUID;

/** The body of enrollment.enrollment.status-changed.v1; see contracts/events. */
public record EnrollmentStatusChangedEvent(
    UUID messageId,
    Instant occurredAt,
    int schemaVersion,
    String traceId,
    String correlationId,
    UUID enrollmentId,
    UUID courseId,
    String courseTitle,
    UUID instructorId,
    UUID studentId,
    String studentName,
    EnrollmentStatus status,
    int statusVersion) {

  private static final int SCHEMA_VERSION = 1;

  public static EnrollmentStatusChangedEvent of(
      Enrollment enrollment, Instant now, String traceId, String correlationId) {
    return new EnrollmentStatusChangedEvent(
        UUID.randomUUID(),
        now,
        SCHEMA_VERSION,
        traceId,
        correlationId,
        enrollment.getId(),
        enrollment.getCourseId(),
        enrollment.getCourseTitle(),
        enrollment.getInstructorId(),
        enrollment.getStudentId(),
        enrollment.getStudentName(),
        enrollment.getStatus(),
        enrollment.getStatusVersion());
  }
}
