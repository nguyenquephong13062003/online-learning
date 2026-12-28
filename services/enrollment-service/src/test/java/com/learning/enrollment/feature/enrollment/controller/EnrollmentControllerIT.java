package com.learning.enrollment.feature.enrollment.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.enrollment.common.security.Role;
import com.learning.enrollment.support.ApiClient;
import com.learning.enrollment.support.ApiClient.User;
import com.learning.enrollment.support.FakeCourseService;
import com.learning.enrollment.support.IntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class EnrollmentControllerIT {

  private static final String ENROLLMENTS = "/api/v1/enrollments";

  private final User student = User.random(Role.STUDENT);
  private final User instructor = User.random(Role.INSTRUCTOR);
  private final UUID courseId = UUID.randomUUID();

  private final ApiClient api;

  EnrollmentControllerIT(@Autowired ApiClient api) {
    this.api = api;
    FakeCourseService.INSTRUCTORS.put(courseId, instructor.id());
  }

  @Test
  void enroll_openCourse_createsActiveEnrollment() throws Exception {
    var created = enroll(student, courseId);

    String id = api.read(created, "/data/id");
    created
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", endsWith(id)))
        .andExpect(jsonPath("$.data.status").value("ACTIVE"))
        .andExpect(jsonPath("$.data.studentId").value(student.id().toString()))
        .andExpect(jsonPath("$.data.studentName").value(student.name()))
        .andExpect(jsonPath("$.data.instructorId").value(instructor.id().toString()))
        .andExpect(jsonPath("$.data.courseTitle").value("Java căn bản"))
        .andExpect(jsonPath("$.data.cancelledAt").doesNotExist());
  }

  @Test
  void enroll_twice_returnsConflict() throws Exception {
    enroll(student, courseId).andExpect(status().isCreated());

    enroll(student, courseId)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("ENROLLMENT_EXISTS"));
  }

  @Test
  void enroll_afterCancelling_continuesTheSameEnrollment() throws Exception {
    String id = api.read(enroll(student, courseId), "/data/id");
    cancel(student, id)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("CANCELLED"))
        .andExpect(jsonPath("$.data.cancelledAt").isNotEmpty());

    enroll(student, courseId)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.id").value(id))
        .andExpect(jsonPath("$.data.status").value("ACTIVE"))
        .andExpect(jsonPath("$.data.cancelledAt").doesNotExist());
  }

  @ParameterizedTest
  @ValueSource(strings = {"DRAFT", "ARCHIVED"})
  void enroll_courseThatIsNotOpen_returnsUnprocessable(String courseStatus) throws Exception {
    FakeCourseService.STATUSES.put(courseId, courseStatus);

    enroll(student, courseId)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.errorCode").value("ENROLLMENT_COURSE_NOT_OPEN"));
  }

  @Test
  void enroll_unknownCourse_returnsUnprocessable() throws Exception {
    FakeCourseService.UNKNOWN.add(courseId);

    enroll(student, courseId)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.errorCode").value("ENROLLMENT_COURSE_NOT_OPEN"));
  }

  @Test
  void enroll_courseServiceDown_returnsUnavailableAndSavesNothing() throws Exception {
    FakeCourseService.UNREACHABLE.add(courseId);

    enroll(student, courseId)
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.errorCode").value("DEPENDENCY_UNAVAILABLE"));
    api.get(student, ENROLLMENTS).andExpect(jsonPath("$.data", hasSize(0)));
  }

  @Test
  void enroll_missingCourseId_returnsBadRequest() throws Exception {
    api.post(student, Map.of(), ENROLLMENTS)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("courseId"));
  }

  @Test
  void cancel_twice_returnsConflict() throws Exception {
    String id = api.read(enroll(student, courseId), "/data/id");
    cancel(student, id).andExpect(status().isOk());

    cancel(student, id)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("ENROLLMENT_STATUS_CONFLICT"));
  }

  @Test
  void cancel_enrollmentOfAnotherStudent_returnsNotFound() throws Exception {
    String id = api.read(enroll(student, courseId), "/data/id");

    cancel(User.random(Role.STUDENT), id)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("ENROLLMENT_NOT_FOUND"));
  }

  @Test
  void getById_isLimitedToTheStudentTheInstructorAndAdmin() throws Exception {
    String id = api.read(enroll(student, courseId), "/data/id");

    for (User allowed : new User[] {student, instructor, User.random(Role.ADMIN)}) {
      api.get(allowed, ENROLLMENTS + "/{id}", id)
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.id").value(id));
    }
    for (User refused : new User[] {User.random(Role.STUDENT), User.random(Role.INSTRUCTOR)}) {
      api.get(refused, ENROLLMENTS + "/{id}", id)
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.errorCode").value("ENROLLMENT_NOT_FOUND"));
    }
  }

  @Test
  void search_appliesScopeAndFilters() throws Exception {
    User classmate = User.random(Role.STUDENT);
    enroll(student, courseId);
    enroll(student, UUID.randomUUID());
    cancel(classmate, api.read(enroll(classmate, courseId), "/data/id"));

    api.get(student, ENROLLMENTS)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data", hasSize(2)));
    // A filter narrows the caller's own scope and never widens it.
    api.get(student, ENROLLMENTS + "?studentId=" + classmate.id())
        .andExpect(jsonPath("$.data", hasSize(0)));
    api.get(instructor, ENROLLMENTS + "?sort=studentName")
        .andExpect(jsonPath("$.data", hasSize(2)));
    api.get(instructor, ENROLLMENTS + "?status=CANCELLED&courseId=" + courseId)
        .andExpect(jsonPath("$.data", hasSize(1)))
        .andExpect(jsonPath("$.data[0].studentId").value(classmate.id().toString()));
    api.get(User.random(Role.ADMIN), ENROLLMENTS + "?courseId=" + courseId)
        .andExpect(jsonPath("$.meta.totalElements").value(2));
    api.get(student, ENROLLMENTS + "?sort=courseTitle").andExpect(status().isBadRequest());
  }

  private ResultActions enroll(User user, UUID course) throws Exception {
    return api.post(user, Map.of("courseId", course), ENROLLMENTS);
  }

  private ResultActions cancel(User user, String id) throws Exception {
    return api.post(user, null, ENROLLMENTS + "/{id}/cancel", id);
  }
}
