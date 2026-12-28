package com.learning.enrollment.feature.enrollment.dto;

import com.learning.enrollment.feature.enrollment.entity.EnrollmentStatus;
import java.time.Instant;
import java.util.UUID;

public record EnrollmentResponse(
    UUID id,
    UUID courseId,
    String courseTitle,
    UUID instructorId,
    UUID studentId,
    String studentName,
    EnrollmentStatus status,
    Instant enrolledAt,
    Instant lessonsCompletedAt,
    Instant assessmentPassedAt,
    Instant completedAt,
    Instant cancelledAt) {}
