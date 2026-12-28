package com.learning.enrollment.feature.enrollment.messaging;

import java.time.Instant;
import java.util.UUID;

/** The fields of progress.course-progress.completed.v1 used here; see contracts/events. */
public record CourseProgressCompletedMessage(
    UUID messageId, String correlationId, UUID enrollmentId, Instant completedAt) {}
