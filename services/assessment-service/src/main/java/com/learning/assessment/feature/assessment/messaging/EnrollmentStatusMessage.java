package com.learning.assessment.feature.assessment.messaging;

import com.learning.assessment.feature.assessment.entity.EnrollmentStatus;
import java.util.UUID;

/** The fields of enrollment.enrollment.status-changed.v1 used here; see contracts/events. */
public record EnrollmentStatusMessage(
    UUID messageId,
    String correlationId,
    UUID enrollmentId,
    UUID courseId,
    String courseTitle,
    UUID studentId,
    String studentName,
    EnrollmentStatus status,
    int statusVersion) {}
