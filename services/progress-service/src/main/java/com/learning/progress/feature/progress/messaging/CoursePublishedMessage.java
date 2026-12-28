package com.learning.progress.feature.progress.messaging;

import java.util.List;
import java.util.UUID;

/** The fields of course.course.published.v1 used here; see contracts/events. */
public record CoursePublishedMessage(
    UUID messageId, String correlationId, UUID courseId, List<UUID> lessonIds) {}
