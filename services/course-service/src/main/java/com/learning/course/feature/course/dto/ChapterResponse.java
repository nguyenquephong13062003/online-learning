package com.learning.course.feature.course.dto;

import java.util.List;
import java.util.UUID;

public record ChapterResponse(
    UUID id, String title, int sortOrder, List<LessonSummaryResponse> lessons, long version) {}
