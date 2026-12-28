package com.learning.course.feature.course.dto;

import com.learning.course.feature.course.entity.CourseStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CourseResponse(
    UUID id,
    String title,
    String description,
    UUID instructorId,
    String instructorName,
    CourseStatus status,
    Instant publishedAt,
    Instant archivedAt,
    List<ChapterResponse> chapters,
    long version) {}
