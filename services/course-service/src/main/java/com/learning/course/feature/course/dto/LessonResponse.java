package com.learning.course.feature.course.dto;

import java.util.UUID;

public record LessonResponse(
    UUID id,
    UUID courseId,
    UUID chapterId,
    String title,
    String content,
    String videoUrl,
    int sortOrder,
    long version) {}
