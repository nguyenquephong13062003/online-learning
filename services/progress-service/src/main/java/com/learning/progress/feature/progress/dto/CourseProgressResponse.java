package com.learning.progress.feature.progress.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CourseProgressResponse(
    UUID enrollmentId,
    UUID courseId,
    UUID studentId,
    long completedLessons,
    long totalLessons,
    int percent,
    List<UUID> completedLessonIds,
    Instant completedAt) {}
