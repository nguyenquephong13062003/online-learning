package com.learning.course.feature.course.dto;

import com.learning.course.feature.course.entity.CourseStatus;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CourseSearchRequest(
    @Size(min = 1, max = 100) String q, UUID instructorId, CourseStatus status) {}
