package com.learning.notification.feature.notification.messaging;

import java.math.BigDecimal;
import java.util.UUID;

/** The fields of assessment.attempt.graded.v1 used here; see contracts/events. */
public record AttemptGradedMessage(
    UUID messageId,
    String correlationId,
    UUID courseId,
    String courseTitle,
    UUID studentId,
    BigDecimal score,
    boolean passed) {}
