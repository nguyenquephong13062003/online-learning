package com.learning.course.feature.outbox.service;

import static com.learning.course.support.CourseFixture.COURSES;
import static org.assertj.core.api.Assertions.assertThat;

import com.learning.course.common.security.Role;
import com.learning.course.support.ApiClient;
import com.learning.course.support.ApiClient.User;
import com.learning.course.support.CourseFixture;
import com.learning.course.support.EventContract;
import com.learning.course.support.IntegrationTest;
import com.learning.course.support.TopicReader;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

@IntegrationTest
class OutboxPublisherIT {

  private static final String TOPIC = "course.course.published.v1";

  private final User instructor = User.random(Role.INSTRUCTOR);

  private final ApiClient api;
  private final CourseFixture fixture;
  private final TopicReader topicReader;
  private final OutboxService outboxService;

  OutboxPublisherIT(
      @Autowired ApiClient api,
      @Autowired CourseFixture fixture,
      @Autowired TopicReader topicReader,
      @Autowired OutboxService outboxService) {
    this.api = api;
    this.fixture = fixture;
    this.topicReader = topicReader;
    this.outboxService = outboxService;
  }

  @Test
  void publishWaiting_publishedCourse_sendsMessageThatMatchesTheContract() throws Exception {
    var course = fixture.published(instructor, "Java");
    // A refused second attempt must not send another message.
    api.post(instructor, null, COURSES + "/{id}/publish", course.courseId());

    while (outboxService.publishWaiting() > 0) {
      // Other tests leave messages behind, and each run sends at most one batch.
    }

    var messages = topicReader.read(TOPIC, course.courseId(), 1);
    assertThat(messages).hasSize(1);
    JsonNode message = messages.getFirst();
    assertThat(Set.copyOf(message.propertyNames()))
        .containsAll(EventContract.requiredFields(TOPIC))
        .isSubsetOf(EventContract.allFields(TOPIC));
    assertThat(message.get("schemaVersion").asInt()).isEqualTo(1);
    assertThat(message.get("occurredAt").asString()).endsWith("Z");
    assertThat(message.get("correlationId").asString()).isNotBlank();
    assertThat(message.get("instructorId").asString()).isEqualTo(instructor.id().toString());
    assertThat(message.get("lessonIds").get(0).asString()).isEqualTo(course.lessonId());
  }
}
