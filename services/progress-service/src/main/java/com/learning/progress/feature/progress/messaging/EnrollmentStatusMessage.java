package com.learning.progress.feature.progress.messaging;

import com.learning.progress.feature.progress.entity.EnrollmentStatus;
import java.util.UUID;

/** The fields of enrollment.enrollment.status-changed.v1 used here; see contracts/events. */
public record EnrollmentStatusMessage(
    UUID messageId,
    String correlationId,
    UUID enrollmentId,
    UUID courseId,
    UUID instructorId,
    UUID studentId,
    EnrollmentStatus status,
    int statusVersion) {}
