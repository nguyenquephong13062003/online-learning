package com.learning.course.feature.course.repository;

import java.util.UUID;

public record LessonCount(UUID courseId, long lessonCount) {}
