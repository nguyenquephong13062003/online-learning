package com.learning.notification.feature.notification.controller;

import static com.learning.notification.support.EventSender.ATTEMPT_GRADED;
import static com.learning.notification.support.EventSender.STATUS_CHANGED;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.notification.common.security.Role;
import com.learning.notification.support.ApiClient;
import com.learning.notification.support.ApiClient.User;
import com.learning.notification.support.EventSender;
import com.learning.notification.support.IntegrationTest;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class NotificationControllerIT {

  private static final String NOTIFICATIONS = "/api/v1/notifications";

  private final User student = User.random(Role.STUDENT);

  private final ApiClient api;
  private final EventSender events;

  NotificationControllerIT(@Autowired ApiClient api, @Autowired EventSender events) {
    this.api = api;
    this.events = events;
  }

  @Test
  void listMine_showsOneNotificationForEachEvent() throws Exception {
    UUID courseId = UUID.randomUUID();
    Map<String, Object> course = Map.of("courseId", courseId, "courseTitle", "Java căn bản");
    enrollment("ACTIVE", course);
    enrollment("CANCELLED", course);
    enrollment("COMPLETED", course);

    api.get(student, NOTIFICATIONS + "?sort=createdAt,asc")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.meta.totalElements").value(3))
        .andExpect(jsonPath("$.data[*].type", contains("ENROLLED", "CANCELLED", "COMPLETED")))
        .andExpect(jsonPath("$.data[0].message").value("Bạn đã ghi danh khóa Java căn bản"))
        .andExpect(jsonPath("$.data[0].courseId").value(courseId.toString()))
        .andExpect(jsonPath("$.data[0].courseTitle").value("Java căn bản"))
        .andExpect(jsonPath("$.data[0].createdAt").isNotEmpty())
        .andExpect(jsonPath("$.data[0].score").doesNotExist())
        .andExpect(jsonPath("$.data[0].passed").doesNotExist())
        .andExpect(jsonPath("$.data[0].readAt").doesNotExist())
        .andExpect(jsonPath("$.data[2].message", containsString("hoàn thành khóa Java căn bản")));
    api.get(student, NOTIFICATIONS).andExpect(jsonPath("$.data[0].type").value("COMPLETED"));
  }

  @Test
  void listMine_gradedAttempt_showsScoreAndResult() throws Exception {
    grade(80, true);
    grade(33.33, false);

    api.get(student, NOTIFICATIONS + "?sort=createdAt,asc")
        .andExpect(jsonPath("$.data", hasSize(2)))
        .andExpect(jsonPath("$.data[0].type").value("ASSESSMENT_GRADED"))
        .andExpect(jsonPath("$.data[0].score").value(80.0))
        .andExpect(jsonPath("$.data[0].passed").value(true))
        .andExpect(
            jsonPath("$.data[0].message")
                .value("Bạn đạt bài kiểm tra khóa Java căn bản với 80 điểm"))
        .andExpect(jsonPath("$.data[1].passed").value(false))
        .andExpect(jsonPath("$.data[1].message", containsString("33.33 điểm")))
        .andExpect(jsonPath("$.data[1].message", containsString("chưa đạt")));
  }

  @Test
  void markRead_repeated_keepsTheFirstTime() throws Exception {
    enrollment("ACTIVE", Map.of());
    grade(80, true);
    String id = api.read(api.get(student, NOTIFICATIONS), "/data/0/id");

    var first = api.post(student, null, NOTIFICATIONS + "/{id}/read", id);
    first.andExpect(status().isOk()).andExpect(jsonPath("$.data.readAt").isNotEmpty());
    // The database keeps microseconds, so the second answer is compared with a third one.
    var second = api.post(student, null, NOTIFICATIONS + "/{id}/read", id);
    api.post(student, null, NOTIFICATIONS + "/{id}/read", id)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.readAt").value(api.read(second, "/data/readAt")));

    api.get(student, NOTIFICATIONS + "?unread=true")
        .andExpect(jsonPath("$.data", hasSize(1)))
        .andExpect(jsonPath("$.data[0].type").value("ENROLLED"));
    api.get(student, NOTIFICATIONS + "?unread=false")
        .andExpect(jsonPath("$.data", hasSize(1)))
        .andExpect(jsonPath("$.data[0].id").value(id));
  }

  @Test
  void notifications_ofSomebodyElse_areHidden() throws Exception {
    enrollment("ACTIVE", Map.of());
    String id = api.read(api.get(student, NOTIFICATIONS), "/data/0/id");
    User other = User.random(Role.STUDENT);

    api.get(other, NOTIFICATIONS).andExpect(jsonPath("$.data", hasSize(0)));
    api.post(other, null, NOTIFICATIONS + "/{id}/read", id)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("NOTIFICATION_NOT_FOUND"));
  }

  @Test
  void listMine_invalidParameters_returnsBadRequest() throws Exception {
    api.get(student, NOTIFICATIONS + "?sort=type").andExpect(status().isBadRequest());
    api.get(student, NOTIFICATIONS + "?unread=maybe").andExpect(status().isBadRequest());
  }

  private void enrollment(String status, Map<String, Object> course) throws Exception {
    var fields = new HashMap<>(course);
    fields.put("status", status);
    events.deliver(STATUS_CHANGED, UUID.randomUUID(), student, fields);
  }

  private void grade(double score, boolean passed) throws Exception {
    events.deliver(
        ATTEMPT_GRADED, UUID.randomUUID(), student, Map.of("score", score, "passed", passed));
  }
}
