package com.learning.course.feature.course.dto;

import com.learning.course.feature.course.entity.CourseStatus;
import java.time.Instant;
import java.util.UUID;

public record CourseSummaryResponse(
    UUID id,
    String title,
    UUID instructorId,
    String instructorName,
    CourseStatus status,
    long lessonCount,
    Instant publishedAt) {}
