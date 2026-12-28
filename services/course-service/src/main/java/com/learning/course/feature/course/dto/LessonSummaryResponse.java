package com.learning.course.feature.course.dto;

import java.util.UUID;

public record LessonSummaryResponse(UUID id, String title, int sortOrder) {}
