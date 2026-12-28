package com.learning.progress.support;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.progress.common.security.Role;
import com.learning.progress.support.ApiClient.User;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.kafka.core.KafkaTemplate;

/** Sets up courses and enrollments through Kafka, the way the other services do. */
public class ProgressFixture {

  public static final String COURSE_PUBLISHED = "course.course.published.v1";
  public static final String STATUS_CHANGED = "enrollment.enrollment.status-changed.v1";
  public static final String PROGRESS = "/api/v1/course-progress";

  /** A student enrolled in a published course. */
  public record Learning(UUID courseId, List<UUID> lessonIds, UUID enrollmentId, User student) {}

  private final ApiClient api;
  private final KafkaTemplate<Object, Object> kafka;

  public ProgressFixture(ApiClient api, KafkaTemplate<Object, Object> kafka) {
    this.api = api;
    this.kafka = kafka;
  }

  /** Returns once both events are visible through the API. */
  public Learning start(User instructor, int lessonCount) throws Exception {
    var learning =
        new Learning(
            UUID.randomUUID(),
            IntStream.range(0, lessonCount).mapToObj(i -> UUID.randomUUID()).toList(),
            UUID.randomUUID(),
            User.random(Role.STUDENT));
    publishCourse(UUID.randomUUID(), learning);
    changeStatus(UUID.randomUUID(), instructor, learning, "ACTIVE", 1);
    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() ->
            api.get(learning.student(), PROGRESS + "/{id}", learning.enrollmentId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalLessons").value(lessonCount)));
    return learning;
  }

  public void publishCourse(UUID messageId, Learning learning) throws Exception {
    send(
        COURSE_PUBLISHED,
        learning.courseId(),
        Map.of(
            "messageId", messageId,
            "courseId", learning.courseId(),
            "lessonIds", learning.lessonIds()));
  }

  public void changeStatus(
      UUID messageId, User instructor, Learning learning, String status, int statusVersion)
      throws Exception {
    send(
        STATUS_CHANGED,
        learning.enrollmentId(),
        Map.of(
            "messageId", messageId,
            "enrollmentId", learning.enrollmentId(),
            "courseId", learning.courseId(),
            "instructorId", instructor.id(),
            "studentId", learning.student().id(),
            "status", status,
            "statusVersion", statusVersion));
  }

  private void send(String topic, UUID key, Map<String, Object> fields) throws Exception {
    kafka.send(topic, key.toString(), EventContract.message(topic, fields)).get();
  }
}
