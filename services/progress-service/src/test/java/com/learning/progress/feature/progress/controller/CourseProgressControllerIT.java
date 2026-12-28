package com.learning.progress.feature.progress.controller;

import static com.learning.progress.support.ProgressFixture.PROGRESS;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.progress.common.security.Role;
import com.learning.progress.support.ApiClient;
import com.learning.progress.support.ApiClient.User;
import com.learning.progress.support.IntegrationTest;
import com.learning.progress.support.ProgressFixture;
import com.learning.progress.support.ProgressFixture.Learning;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class CourseProgressControllerIT {

  private final User instructor = User.random(Role.INSTRUCTOR);

  private final ApiClient api;
  private final ProgressFixture fixture;

  CourseProgressControllerIT(@Autowired ApiClient api, @Autowired ProgressFixture fixture) {
    this.api = api;
    this.fixture = fixture;
  }

  @Test
  void completeLesson_repeated_countsTheLessonOnce() throws Exception {
    Learning learning = fixture.start(instructor, 3);
    UUID lesson = learning.lessonIds().getFirst();

    for (int i = 0; i < 2; i++) {
      complete(learning, lesson)
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.completedLessons").value(1))
          .andExpect(jsonPath("$.data.totalLessons").value(3))
          .andExpect(jsonPath("$.data.percent").value(33))
          .andExpect(jsonPath("$.data.completedLessonIds[0]").value(lesson.toString()))
          .andExpect(jsonPath("$.data.completedAt").doesNotExist());
    }
  }

  @Test
  void completeLesson_lastLesson_finishesTheCourse() throws Exception {
    Learning learning = fixture.start(instructor, 2);
    complete(learning, learning.lessonIds().getLast());

    complete(learning, learning.lessonIds().getFirst())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.percent").value(100))
        .andExpect(jsonPath("$.data.completedAt").isNotEmpty());
  }

  @Test
  void completeLesson_lessonOfAnotherCourse_returnsUnprocessable() throws Exception {
    Learning learning = fixture.start(instructor, 1);

    complete(learning, UUID.randomUUID())
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.errorCode").value("LESSON_NOT_IN_COURSE"));
  }

  @Test
  void completeLesson_missingLessonId_returnsBadRequest() throws Exception {
    Learning learning = fixture.start(instructor, 1);

    api.post(
            learning.student(),
            Map.of(),
            PROGRESS + "/{id}/complete-lesson",
            learning.enrollmentId())
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("lessonId"));
  }

  @Test
  void cancelledEnrollment_blocksLearningButKeepsTheProgress() throws Exception {
    Learning learning = fixture.start(instructor, 2);
    UUID first = learning.lessonIds().getFirst();
    UUID second = learning.lessonIds().getLast();
    complete(learning, first).andExpect(status().isOk());

    fixture.changeStatus(UUID.randomUUID(), instructor, learning, "CANCELLED", 2);
    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() ->
            complete(learning, first)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ENROLLMENT_NOT_ACTIVE")));

    fixture.changeStatus(UUID.randomUUID(), instructor, learning, "ACTIVE", 3);
    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() ->
            complete(learning, second)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.percent").value(100)));
  }

  @Test
  void getByEnrollment_isLimitedToTheStudentTheInstructorAndAdmin() throws Exception {
    Learning learning = fixture.start(instructor, 1);

    for (User allowed : new User[] {learning.student(), instructor, User.random(Role.ADMIN)}) {
      api.get(allowed, PROGRESS + "/{id}", learning.enrollmentId()).andExpect(status().isOk());
    }
    for (User refused : new User[] {User.random(Role.STUDENT), User.random(Role.INSTRUCTOR)}) {
      api.get(refused, PROGRESS + "/{id}", learning.enrollmentId())
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.errorCode").value("COURSE_PROGRESS_NOT_FOUND"));
    }
    api.post(
            User.random(Role.STUDENT),
            Map.of("lessonId", learning.lessonIds().getFirst()),
            PROGRESS + "/{id}/complete-lesson",
            learning.enrollmentId())
        .andExpect(status().isNotFound());
  }

  @Test
  void search_appliesScopeAndCountsEachStudent() throws Exception {
    Learning started = fixture.start(instructor, 4);
    Learning untouched = fixture.start(instructor, 1);
    complete(started, started.lessonIds().getFirst());

    api.get(instructor, PROGRESS + "?sort=createdAt,asc")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data", hasSize(2)))
        .andExpect(jsonPath("$.data[0].enrollmentId").value(started.enrollmentId().toString()))
        .andExpect(jsonPath("$.data[0].percent").value(25))
        .andExpect(jsonPath("$.data[1].completedLessons").value(0))
        .andExpect(jsonPath("$.data[1].totalLessons").value(1));
    api.get(started.student(), PROGRESS).andExpect(jsonPath("$.data", hasSize(1)));
    api.get(started.student(), PROGRESS + "?studentId=" + untouched.student().id())
        .andExpect(jsonPath("$.data", hasSize(0)));
    api.get(User.random(Role.ADMIN), PROGRESS + "?courseId=" + untouched.courseId())
        .andExpect(jsonPath("$.data", hasSize(1)));
    api.get(instructor, PROGRESS + "?sort=percent").andExpect(status().isBadRequest());
  }

  private ResultActions complete(Learning learning, UUID lessonId) throws Exception {
    return api.post(
        learning.student(),
        Map.of("lessonId", lessonId),
        PROGRESS + "/{id}/complete-lesson",
        learning.enrollmentId());
  }
}
