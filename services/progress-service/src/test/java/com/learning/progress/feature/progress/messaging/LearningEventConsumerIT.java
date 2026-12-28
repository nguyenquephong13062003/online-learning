package com.learning.progress.feature.progress.messaging;

import static com.learning.progress.support.ProgressFixture.PROGRESS;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.progress.common.security.Role;
import com.learning.progress.support.ApiClient;
import com.learning.progress.support.ApiClient.User;
import com.learning.progress.support.IntegrationTest;
import com.learning.progress.support.ProgressFixture;
import com.learning.progress.support.ProgressFixture.Learning;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

@IntegrationTest
class LearningEventConsumerIT {

  private final User instructor = User.random(Role.INSTRUCTOR);

  private final ApiClient api;
  private final ProgressFixture fixture;
  private final JdbcClient jdbcClient;

  LearningEventConsumerIT(
      @Autowired ApiClient api,
      @Autowired ProgressFixture fixture,
      @Autowired JdbcClient jdbcClient) {
    this.api = api;
    this.fixture = fixture;
    this.jdbcClient = jdbcClient;
  }

  @Test
  void repeatedAndLateMessages_changeNothing() throws Exception {
    var learning =
        new Learning(
            UUID.randomUUID(),
            List.of(UUID.randomUUID(), UUID.randomUUID()),
            UUID.randomUUID(),
            User.random(Role.STUDENT));
    UUID courseMessage = UUID.randomUUID();
    UUID enrollmentMessage = UUID.randomUUID();
    fixture.publishCourse(courseMessage, learning);
    fixture.publishCourse(courseMessage, learning);
    fixture.changeStatus(enrollmentMessage, instructor, learning, "ACTIVE", 1);
    fixture.changeStatus(enrollmentMessage, instructor, learning, "ACTIVE", 1);
    fixture.changeStatus(UUID.randomUUID(), instructor, learning, "ACTIVE", 3);
    UUID lateMessage = UUID.randomUUID();
    fixture.changeStatus(lateMessage, instructor, learning, "CANCELLED", 2);
    // Sent with the same key as the other status changes, so it is handled last.
    awaitHandled(courseMessage);
    awaitHandled(lateMessage);

    api.get(learning.student(), PROGRESS + "/{id}", learning.enrollmentId())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.totalLessons").value(2));
    api.post(
            learning.student(),
            Map.of("lessonId", learning.lessonIds().getFirst()),
            PROGRESS + "/{id}/complete-lesson",
            learning.enrollmentId())
        .andExpect(status().isOk());
  }

  private void awaitHandled(UUID messageId) {
    await()
        .atMost(Duration.ofSeconds(20))
        .until(() ->
            jdbcClient
                .sql("select exists(select 1 from processed_messages where message_id = :id)")
                .param("id", messageId)
                .query(Boolean.class)
                .single());
  }
}
