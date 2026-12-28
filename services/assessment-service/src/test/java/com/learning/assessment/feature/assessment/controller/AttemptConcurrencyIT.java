package com.learning.assessment.feature.assessment.controller;

import static com.learning.assessment.support.AssessmentFixture.answers;
import static org.assertj.core.api.Assertions.assertThat;

import com.learning.assessment.common.security.Role;
import com.learning.assessment.support.ApiClient.User;
import com.learning.assessment.support.AssessmentFixture;
import com.learning.assessment.support.AssessmentFixture.Exam;
import com.learning.assessment.support.IntegrationTest;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

@IntegrationTest
class AttemptConcurrencyIT {

  private static final int REQUESTS = 6;
  private static final int MAX_ATTEMPTS = 2;

  private final AssessmentFixture fixture;
  private final JdbcClient jdbcClient;

  AttemptConcurrencyIT(@Autowired AssessmentFixture fixture, @Autowired JdbcClient jdbcClient) {
    this.fixture = fixture;
    this.jdbcClient = jdbcClient;
  }

  @RepeatedTest(3)
  void submit_manyAtOnce_neverExceedsTheLimit() throws Exception {
    Exam exam = fixture.published(User.random(Role.INSTRUCTOR), 1, 70, MAX_ATTEMPTS);
    User student = fixture.enrolledStudent(exam);

    List<Integer> statuses = submitAtOnce(student, exam, () -> UUID.randomUUID().toString());

    assertThat(Collections.frequency(statuses, 201)).isEqualTo(MAX_ATTEMPTS);
    assertThat(Collections.frequency(statuses, 422)).isEqualTo(REQUESTS - MAX_ATTEMPTS);
    assertThat(count("attempts", "student_id::text", student)).isEqualTo(MAX_ATTEMPTS);
    assertThat(count("outbox_events", "payload ->> 'studentId'", student)).isEqualTo(MAX_ATTEMPTS);
  }

  @RepeatedTest(3)
  void submit_sameKeyManyTimesAtOnce_savesOneAttempt() throws Exception {
    Exam exam = fixture.published(User.random(Role.INSTRUCTOR), 1, 70, MAX_ATTEMPTS);
    User student = fixture.enrolledStudent(exam);

    assertThat(submitAtOnce(student, exam, () -> "one-key")).containsOnly(201);

    assertThat(count("attempts", "student_id::text", student)).isEqualTo(1);
    assertThat(count("outbox_events", "payload ->> 'studentId'", student)).isEqualTo(1);
  }

  private List<Integer> submitAtOnce(User student, Exam exam, Supplier<String> key) {
    try (var executor = Executors.newFixedThreadPool(REQUESTS)) {
      var calls =
          IntStream.range(0, REQUESTS)
              .mapToObj(i ->
                  CompletableFuture.supplyAsync(() -> submit(student, exam, key.get()), executor))
              .toList();
      return calls.stream().map(CompletableFuture::join).toList();
    }
  }

  private int submit(User student, Exam exam, String key) {
    try {
      return fixture
          .submit(student, exam, key, answers(exam, 1))
          .andReturn()
          .getResponse()
          .getStatus();
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }

  private int count(String table, String studentColumn, User student) {
    return jdbcClient
        .sql("select count(*) from " + table + " where " + studentColumn + " = :studentId")
        .param("studentId", student.id().toString())
        .query(Integer.class)
        .single();
  }
}
