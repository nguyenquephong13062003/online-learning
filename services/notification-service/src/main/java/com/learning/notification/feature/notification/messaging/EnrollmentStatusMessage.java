package com.learning.notification.feature.notification.messaging;

import java.util.UUID;

/** The fields of enrollment.enrollment.status-changed.v1 used here; see contracts/events. */
public record EnrollmentStatusMessage(
    UUID messageId,
    String correlationId,
    UUID courseId,
    String courseTitle,
    UUID studentId,
    EnrollmentStatus status) {}
