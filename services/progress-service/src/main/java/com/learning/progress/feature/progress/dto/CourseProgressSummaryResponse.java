package com.learning.progress.feature.progress.dto;

import java.time.Instant;
import java.util.UUID;

public record CourseProgressSummaryResponse(
    UUID enrollmentId,
    UUID courseId,
    UUID studentId,
    long completedLessons,
    long totalLessons,
    int percent,
    Instant completedAt) {}
