package com.learning.progress.feature.progress.dto;

import java.util.UUID;

public record CourseProgressSearchRequest(UUID courseId, UUID studentId) {}
