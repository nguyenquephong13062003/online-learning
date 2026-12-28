package com.learning.course.feature.course.messaging;

import static com.learning.course.support.CourseFixture.COURSES;
import static com.learning.course.support.CourseFixture.LESSONS;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.course.common.security.Role;
import com.learning.course.support.ApiClient;
import com.learning.course.support.ApiClient.User;
import com.learning.course.support.CourseFixture;
import com.learning.course.support.EventContract;
import com.learning.course.support.IntegrationTest;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

/** Enrollment events decide who may open a lesson. */
@IntegrationTest
class LessonAccessIT {

  private final User instructor = User.random(Role.INSTRUCTOR);
  private final User student = User.random(Role.STUDENT);
  private final UUID enrollmentId = UUID.randomUUID();

  private final ApiClient api;
  private final CourseFixture fixture;
  private final KafkaTemplate<Object, Object> kafka;

  private CourseFixture.Published course;

  LessonAccessIT(
      @Autowired ApiClient api,
      @Autowired CourseFixture fixture,
      @Autowired KafkaTemplate<Object, Object> kafka) {
    this.api = api;
    this.fixture = fixture;
    this.kafka = kafka;
  }

  @BeforeEach
  void publishCourse() throws Exception {
    course = fixture.published(instructor, "Java");
  }

  @Test
  void getById_withoutEnrollment_onlyOwnerAndAdminSeeTheContent() throws Exception {
    for (User allowed : new User[] {instructor, User.random(Role.ADMIN)}) {
      api.get(allowed, LESSONS + "/{id}", course.lessonId())
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.content").value("Nội dung"));
    }
    for (User refused : new User[] {student, User.random(Role.INSTRUCTOR)}) {
      api.get(refused, LESSONS + "/{id}", course.lessonId()).andExpect(status().isNotFound());
    }
  }

  @Test
  void getById_enrollmentChanges_followsTheLatestStatus() throws Exception {
    send(UUID.randomUUID(), "ACTIVE", 1);
    awaitLesson(200);

    send(UUID.randomUUID(), "CANCELLED", 2);
    awaitLesson(404);

    send(UUID.randomUUID(), "ACTIVE", 3);
    awaitLesson(200);
  }

  @Test
  void onStatusChanged_repeatedAndLateMessages_areIgnored() throws Exception {
    UUID messageId = UUID.randomUUID();
    send(messageId, "ACTIVE", 1);
    send(messageId, "ACTIVE", 1);
    send(UUID.randomUUID(), "COMPLETED", 3);
    send(UUID.randomUUID(), "CANCELLED", 2);
    // Same key, so this one is handled only after all the others.
    User next = User.random(Role.STUDENT);
    sendFor(next, UUID.randomUUID(), UUID.randomUUID(), "ACTIVE", 1);

    awaitLesson(next, 200);
    api.get(student, LESSONS + "/{id}", course.lessonId()).andExpect(status().isOk());
  }

  @Test
  void archivedCourse_staysVisibleToItsStudents() throws Exception {
    send(UUID.randomUUID(), "ACTIVE", 1);
    awaitLesson(200);

    api.post(instructor, null, COURSES + "/{id}/archive", course.courseId())
        .andExpect(status().isOk());

    api.get(student, LESSONS + "/{id}", course.lessonId()).andExpect(status().isOk());
    api.get(student, COURSES + "/{id}", course.courseId()).andExpect(status().isOk());
    api.get(student, COURSES + "?instructorId=" + instructor.id())
        .andExpect(jsonPath("$.data[0].status").value("ARCHIVED"));
    api.get(User.random(Role.STUDENT), COURSES + "/{id}", course.courseId())
        .andExpect(status().isNotFound());
  }

  private void awaitLesson(int expectedStatus) {
    awaitLesson(student, expectedStatus);
  }

  private void awaitLesson(User user, int expectedStatus) {
    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() ->
            api.get(user, LESSONS + "/{id}", course.lessonId())
                .andExpect(status().is(expectedStatus)));
  }

  private void send(UUID messageId, String status, int statusVersion) throws Exception {
    sendFor(student, enrollmentId, messageId, status, statusVersion);
  }

  private void sendFor(User user, UUID enrollment, UUID messageId, String status, int statusVersion)
      throws Exception {
    String message =
        EventContract.message(
            EnrollmentStatusConsumer.STATUS_CHANGED,
            Map.of(
                "messageId", messageId,
                "enrollmentId", enrollment,
                "courseId", course.courseId(),
                "studentId", user.id(),
                "status", status,
                "statusVersion", statusVersion));
    kafka.send(EnrollmentStatusConsumer.STATUS_CHANGED, enrollmentId.toString(), message).get();
  }
}
