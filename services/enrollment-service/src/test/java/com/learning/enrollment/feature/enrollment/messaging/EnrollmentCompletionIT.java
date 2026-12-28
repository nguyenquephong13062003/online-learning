package com.learning.enrollment.feature.enrollment.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.learning.enrollment.common.security.Role;
import com.learning.enrollment.feature.outbox.service.OutboxService;
import com.learning.enrollment.support.ApiClient;
import com.learning.enrollment.support.ApiClient.User;
import com.learning.enrollment.support.EventContract;
import com.learning.enrollment.support.IntegrationTest;
import com.learning.enrollment.support.TopicReader;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.JsonNode;

@IntegrationTest
class EnrollmentCompletionIT {

  private static final String ENROLLMENTS = "/api/v1/enrollments";

  private final User student = User.random(Role.STUDENT);

  private final ApiClient api;
  private final KafkaTemplate<Object, Object> kafka;
  private final OutboxService outboxService;
  private final TopicReader topicReader;

  private String enrollmentId;

  EnrollmentCompletionIT(
      @Autowired ApiClient api,
      @Autowired KafkaTemplate<Object, Object> kafka,
      @Autowired OutboxService outboxService,
      @Autowired TopicReader topicReader) {
    this.api = api;
    this.kafka = kafka;
    this.outboxService = outboxService;
    this.topicReader = topicReader;
  }

  @BeforeEach
  void enroll() throws Exception {
    enrollmentId =
        api.read(api.post(student, Map.of("courseId", UUID.randomUUID()), ENROLLMENTS), "/data/id");
  }

  @Test
  void bothResults_receivedTwice_completeTheCourseOnce() throws Exception {
    UUID progressMessage = UUID.randomUUID();
    UUID attemptMessage = UUID.randomUUID();
    sendProgressCompleted(progressMessage);
    sendAttempt(attemptMessage, true);
    awaitStatus("COMPLETED");

    sendProgressCompleted(progressMessage);
    sendAttempt(attemptMessage, true);
    sendAttempt(UUID.randomUUID(), true);
    publishOutbox();

    var events = topicReader.read(EnrollmentEventPublisher.STATUS_CHANGED, enrollmentId, 2);
    assertThat(events)
        .extracting(event -> event.get("status").asString())
        .containsExactly("ACTIVE", "COMPLETED");
    assertThat(events)
        .extracting(event -> event.get("statusVersion").asInt())
        .containsExactly(1, 2);
    JsonNode event = events.getLast();
    assertThat(Set.copyOf(event.propertyNames()))
        .containsAll(EventContract.requiredFields(EnrollmentEventPublisher.STATUS_CHANGED))
        .isSubsetOf(EventContract.allFields(EnrollmentEventPublisher.STATUS_CHANGED));
    // The ID of the request that led here is passed on, so one search in the logs shows it all.
    assertThat(event.get("correlationId").asString()).startsWith("test-");
  }

  @Test
  void failedAttempt_doesNotCountAsPassed() throws Exception {
    sendAttempt(UUID.randomUUID(), false);
    sendProgressCompleted(UUID.randomUUID());

    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() ->
            api.get(student, ENROLLMENTS + "/{id}", enrollmentId)
                .andExpect(jsonPath("$.data.lessonsCompletedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.assessmentPassedAt").doesNotExist())
                .andExpect(jsonPath("$.data.status").value("ACTIVE")));
  }

  @Test
  void completedEnrollment_cannotBeCancelled() throws Exception {
    sendProgressCompleted(UUID.randomUUID());
    sendAttempt(UUID.randomUUID(), true);
    awaitStatus("COMPLETED");

    api.post(student, null, ENROLLMENTS + "/{id}/cancel", enrollmentId)
        .andExpect(jsonPath("$.errorCode").value("ENROLLMENT_STATUS_CONFLICT"));
  }

  @Test
  void resultOfUnknownEnrollment_endsInTheDeadLetterTopic() throws Exception {
    enrollmentId = UUID.randomUUID().toString();

    sendProgressCompleted(UUID.randomUUID());

    assertThat(
            topicReader.read(
                LearningResultConsumer.PROGRESS_COMPLETED + ".enrollment-service.dlt",
                enrollmentId,
                1))
        .hasSize(1);
  }

  private void awaitStatus(String expected) {
    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() ->
            api.get(student, ENROLLMENTS + "/{id}", enrollmentId)
                .andExpect(jsonPath("$.data.status").value(expected)));
  }

  private void publishOutbox() {
    while (outboxService.publishWaiting() > 0) {
      // Other tests leave messages behind, and each run sends at most one batch.
    }
  }

  private void sendProgressCompleted(UUID messageId) throws Exception {
    send(LearningResultConsumer.PROGRESS_COMPLETED, messageId, Map.of());
  }

  private void sendAttempt(UUID messageId, boolean passed) throws Exception {
    send(LearningResultConsumer.ATTEMPT_GRADED, messageId, Map.of("passed", passed));
  }

  private void send(String topic, UUID messageId, Map<String, Object> fields) throws Exception {
    var overrides = new HashMap<>(fields);
    overrides.put("messageId", messageId);
    overrides.put("enrollmentId", enrollmentId);
    overrides.put("correlationId", "test-" + messageId);
    kafka.send(topic, enrollmentId, EventContract.message(topic, overrides)).get();
  }
}
