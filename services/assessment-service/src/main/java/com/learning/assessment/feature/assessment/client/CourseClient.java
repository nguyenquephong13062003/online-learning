package com.learning.assessment.feature.assessment.client;

import com.learning.assessment.common.config.RemoteCaller;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
@RequiredArgsConstructor
public class CourseClient {

  private final CourseApi courseApi;
  private final RemoteCaller remoteCaller;

  public Optional<CourseApi.Course> findCourse(UUID id) {
    try {
      return Optional.of(remoteCaller.call("course-service", () -> courseApi.getCourse(id)).data());
    } catch (HttpClientErrorException.NotFound ex) {
      return Optional.empty();
    }
  }
}
