package com.learning.enrollment.feature.enrollment.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.learning.enrollment.common.security.Role;
import com.learning.enrollment.support.ApiClient;
import com.learning.enrollment.support.ApiClient.User;
import com.learning.enrollment.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

@IntegrationTest
class EnrollmentConcurrencyIT {

  private static final int REQUESTS = 6;

  private final User student = User.random(Role.STUDENT);
  private final UUID courseId = UUID.randomUUID();

  private final ApiClient api;
  private final JdbcClient jdbcClient;

  EnrollmentConcurrencyIT(@Autowired ApiClient api, @Autowired JdbcClient jdbcClient) {
    this.api = api;
    this.jdbcClient = jdbcClient;
  }

  @RepeatedTest(3)
  void enroll_manyRequestsAtOnce_createsOneEnrollmentAndOneEvent() throws Exception {
    assertThat(enrollAtOnce()).containsOnlyOnce(201).containsOnly(201, 409);
    assertThat(eventCount()).isEqualTo(1);

    String id = api.read(api.get(student, "/api/v1/enrollments"), "/data/0/id");
    api.post(student, null, "/api/v1/enrollments/{id}/cancel", id);

    assertThat(enrollAtOnce()).containsOnlyOnce(200).containsOnly(200, 409);
    assertThat(eventCount()).isEqualTo(3);
  }

  private List<Integer> enrollAtOnce() {
    try (var executor = Executors.newFixedThreadPool(REQUESTS)) {
      var calls =
          IntStream.range(0, REQUESTS)
              .mapToObj(i -> CompletableFuture.supplyAsync(this::enroll, executor))
              .toList();
      return calls.stream().map(CompletableFuture::join).toList();
    }
  }

  private int enroll() {
    try {
      return api.post(student, Map.of("courseId", courseId), "/api/v1/enrollments")
          .andReturn()
          .getResponse()
          .getStatus();
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }

  private int eventCount() {
    return jdbcClient
        .sql("select count(*) from outbox_events where payload ->> 'studentId' = :studentId")
        .param("studentId", student.id().toString())
        .query(Integer.class)
        .single();
  }
}
