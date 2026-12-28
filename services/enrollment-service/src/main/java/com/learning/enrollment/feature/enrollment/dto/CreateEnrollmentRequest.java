package com.learning.enrollment.feature.enrollment.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateEnrollmentRequest(@NotNull UUID courseId) {}
