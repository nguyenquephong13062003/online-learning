package com.learning.enrollment.support;

import com.learning.enrollment.common.response.ApiResponse;
import com.learning.enrollment.feature.enrollment.client.CourseApi;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * Stands in for course-service. Every ID is a published course; tests register only the IDs that
 * must behave differently, so tests never affect each other.
 */
@TestConfiguration(proxyBeanMethods = false)
public class FakeCourseService {

  public static final Map<UUID, UUID> INSTRUCTORS = new ConcurrentHashMap<>();
  public static final Map<UUID, String> STATUSES = new ConcurrentHashMap<>();
  public static final Set<UUID> UNKNOWN = ConcurrentHashMap.newKeySet();
  public static final Set<UUID> UNREACHABLE = ConcurrentHashMap.newKeySet();

  @Bean
  @Primary
  CourseApi fakeCourseApi() {
    return id -> {
      if (UNREACHABLE.contains(id)) {
        throw new ResourceAccessException("connection refused");
      }
      if (UNKNOWN.contains(id)) {
        throw HttpClientErrorException.create(
            HttpStatus.NOT_FOUND,
            "Not Found",
            HttpHeaders.EMPTY,
            new byte[0],
            StandardCharsets.UTF_8);
      }
      return ApiResponse.of(
          new CourseApi.Course(
              id,
              "Java căn bản",
              INSTRUCTORS.computeIfAbsent(id, key -> UUID.randomUUID()),
              STATUSES.getOrDefault(id, "PUBLISHED")));
    };
  }
}
