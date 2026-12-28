package com.learning.course.feature.course.event;

import com.learning.course.feature.course.entity.Course;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The body of course.course.published.v1; see contracts/events. */
public record CoursePublishedEvent(
    UUID messageId,
    Instant occurredAt,
    int schemaVersion,
    String traceId,
    String correlationId,
    UUID courseId,
    String courseTitle,
    UUID instructorId,
    List<UUID> lessonIds) {

  private static final int SCHEMA_VERSION = 1;

  public static CoursePublishedEvent of(
      Course course, List<UUID> lessonIds, String traceId, String correlationId) {
    return new CoursePublishedEvent(
        UUID.randomUUID(),
        course.getPublishedAt(),
        SCHEMA_VERSION,
        traceId,
        correlationId,
        course.getId(),
        course.getTitle(),
        course.getInstructorId(),
        lessonIds);
  }
}
