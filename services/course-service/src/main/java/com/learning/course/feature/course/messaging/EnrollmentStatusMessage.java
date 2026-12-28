package com.learning.course.feature.course.messaging;

import com.learning.course.feature.course.entity.EnrollmentStatus;
import java.util.UUID;

/** The fields of enrollment.enrollment.status-changed.v1 used here; see contracts/events. */
public record EnrollmentStatusMessage(
    UUID messageId,
    String correlationId,
    UUID enrollmentId,
    UUID courseId,
    UUID studentId,
    EnrollmentStatus status,
    int statusVersion) {}
