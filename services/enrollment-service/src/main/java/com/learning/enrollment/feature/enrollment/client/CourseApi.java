package com.learning.enrollment.feature.enrollment.client;

import com.learning.enrollment.common.response.ApiResponse;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

/** The part of the course-service contract used here. */
public interface CourseApi {

  @GetExchange("/api/v1/courses/{id}")
  ApiResponse<Course> getCourse(@PathVariable UUID id);

  record Course(UUID id, String title, UUID instructorId, String status) {

    public boolean isOpen() {
      return "PUBLISHED".equals(status);
    }
  }
}
