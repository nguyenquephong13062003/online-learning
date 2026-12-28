package com.learning.progress.feature.progress.controller;

import static com.learning.progress.support.ProgressFixture.PROGRESS;
import static org.assertj.core.api.Assertions.assertThat;

import com.learning.progress.common.security.Role;
import com.learning.progress.feature.outbox.service.OutboxService;
import com.learning.progress.support.ApiClient;
import com.learning.progress.support.ApiClient.User;
import com.learning.progress.support.EventContract;
import com.learning.progress.support.IntegrationTest;
import com.learning.progress.support.ProgressFixture;
import com.learning.progress.support.ProgressFixture.Learning;
import com.learning.progress.support.TopicReader;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class LessonCompletionConcurrencyIT {

  private static final String TOPIC = "progress.course-progress.completed.v1";

  private final ApiClient api;
  private final ProgressFixture fixture;
  private final OutboxService outboxService;
  private final TopicReader topicReader;

  LessonCompletionConcurrencyIT(
      @Autowired ApiClient api,
      @Autowired ProgressFixture fixture,
      @Autowired OutboxService outboxService,
      @Autowired TopicReader topicReader) {
    this.api = api;
    this.fixture = fixture;
    this.outboxService = outboxService;
    this.topicReader = topicReader;
  }

  @RepeatedTest(3)
  void completeLesson_lastLessonsAndRepeatsAtOnce_sendOneEvent() throws Exception {
    Learning learning = fixture.start(User.random(Role.INSTRUCTOR), 3);

    try (var executor = Executors.newFixedThreadPool(6)) {
      var calls =
          Stream.concat(learning.lessonIds().stream(), learning.lessonIds().stream())
              .map(lesson ->
                  CompletableFuture.supplyAsync(() -> complete(learning, lesson), executor))
              .toList();
      assertThat(calls).extracting(CompletableFuture::join).containsOnly(200);
    }
    while (outboxService.publishWaiting() > 0) {
      // Other tests leave messages behind, and each run sends at most one batch.
    }

    var events = topicReader.read(TOPIC, learning.enrollmentId().toString(), 1);
    assertThat(events).hasSize(1);
    var event = events.getFirst();
    assertThat(Set.copyOf(event.propertyNames()))
        .containsAll(EventContract.requiredFields(TOPIC))
        .isSubsetOf(EventContract.allFields(TOPIC));
    assertThat(event.get("studentId").asString()).isEqualTo(learning.student().id().toString());
  }

  private int complete(Learning learning, UUID lessonId) {
    try {
      return api.post(
              learning.student(),
              Map.of("lessonId", lessonId),
              PROGRESS + "/{id}/complete-lesson",
              learning.enrollmentId())
          .andReturn()
          .getResponse()
          .getStatus();
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }
}
