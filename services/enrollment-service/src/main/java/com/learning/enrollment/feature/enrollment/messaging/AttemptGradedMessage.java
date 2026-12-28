package com.learning.enrollment.feature.enrollment.messaging;

import java.time.Instant;
import java.util.UUID;

/** The fields of assessment.attempt.graded.v1 used here; see contracts/events. */
public record AttemptGradedMessage(
    UUID messageId, String correlationId, UUID enrollmentId, boolean passed, Instant submittedAt) {}
