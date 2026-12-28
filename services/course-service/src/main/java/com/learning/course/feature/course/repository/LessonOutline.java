package com.learning.course.feature.course.repository;

import java.util.UUID;

/** A lesson without its content, which may be long and is not needed in the table of contents. */
public record LessonOutline(UUID id, UUID chapterId, String title, int sortOrder) {}
