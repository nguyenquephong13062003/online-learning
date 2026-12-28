package com.learning.enrollment.feature.enrollment.dto;

import com.learning.enrollment.feature.enrollment.entity.EnrollmentStatus;
import java.util.UUID;

public record EnrollmentSearchRequest(UUID courseId, UUID studentId, EnrollmentStatus status) {}
