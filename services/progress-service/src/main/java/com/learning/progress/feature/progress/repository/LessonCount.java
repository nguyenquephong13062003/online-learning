package com.learning.progress.feature.progress.repository;

import java.util.UUID;

/** How many lessons belong to a course, or are finished in one enrollment. */
public record LessonCount(UUID id, long lessonCount) {}
