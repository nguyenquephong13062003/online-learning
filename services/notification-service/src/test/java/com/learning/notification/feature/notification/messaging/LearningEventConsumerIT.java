package com.learning.notification.feature.notification.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.learning.notification.common.security.Role;
import com.learning.notification.support.ApiClient;
import com.learning.notification.support.ApiClient.User;
import com.learning.notification.support.EventSender;
import com.learning.notification.support.IntegrationTest;
import com.learning.notification.support.TopicReader;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class LearningEventConsumerIT {

  private final User student = User.random(Role.STUDENT);

  private final ApiClient api;
  private final EventSender events;
  private final TopicReader topicReader;

  LearningEventConsumerIT(
      @Autowired ApiClient api, @Autowired EventSender events, @Autowired TopicReader topicReader) {
    this.api = api;
    this.events = events;
    this.topicReader = topicReader;
  }

  @Test
  void repeatedMessage_notifiesOnce() throws Exception {
    UUID messageId = UUID.randomUUID();
    events.send(EventSender.ATTEMPT_GRADED, messageId, student, Map.of());
    events.send(EventSender.ATTEMPT_GRADED, messageId, student, Map.of());
    // Has the same key, so it is handled after both copies.
    events.deliver(EventSender.ATTEMPT_GRADED, UUID.randomUUID(), student, Map.of());

    api.get(student, "/api/v1/notifications").andExpect(jsonPath("$.data", hasSize(2)));
  }

  @Test
  void unreadableMessage_endsInTheDeadLetterTopicAndDoesNotBlockOthers() throws Exception {
    events.send(EventSender.STATUS_CHANGED, UUID.randomUUID(), student, Map.of("status", "PAUSED"));

    events.deliver(EventSender.STATUS_CHANGED, UUID.randomUUID(), student, Map.of());

    api.get(student, "/api/v1/notifications").andExpect(jsonPath("$.data", hasSize(1)));
    assertThat(
            topicReader.read(
                EventSender.STATUS_CHANGED + ".notification-service.dlt",
                student.id().toString(),
                1))
        .hasSize(1);
  }
}
