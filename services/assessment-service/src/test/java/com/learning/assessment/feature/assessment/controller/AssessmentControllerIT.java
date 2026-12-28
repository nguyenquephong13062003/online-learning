package com.learning.assessment.feature.assessment.controller;

import static com.learning.assessment.support.AssessmentFixture.ASSESSMENTS;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.assessment.common.security.Role;
import com.learning.assessment.support.ApiClient;
import com.learning.assessment.support.ApiClient.User;
import com.learning.assessment.support.AssessmentFixture;
import com.learning.assessment.support.AssessmentFixture.Exam;
import com.learning.assessment.support.FakeCourseService;
import com.learning.assessment.support.IntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class AssessmentControllerIT {

  private final User instructor = User.random(Role.INSTRUCTOR);
  private final UUID courseId = UUID.randomUUID();

  private final ApiClient api;
  private final AssessmentFixture fixture;

  AssessmentControllerIT(@Autowired ApiClient api, @Autowired AssessmentFixture fixture) {
    this.api = api;
    this.fixture = fixture;
    FakeCourseService.INSTRUCTORS.put(courseId, instructor.id());
  }

  @Test
  void create_onlyRequiredFields_usesTheDefaults() throws Exception {
    var created = create(instructor, courseId);

    created
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", endsWith(api.read(created, "/data/id"))))
        .andExpect(jsonPath("$.data.status").value("DRAFT"))
        .andExpect(jsonPath("$.data.courseId").value(courseId.toString()))
        .andExpect(jsonPath("$.data.passScore").value(70))
        .andExpect(jsonPath("$.data.maxAttempts").value(3))
        .andExpect(jsonPath("$.data.questions", hasSize(0)))
        .andExpect(jsonPath("$.data.publishedAt").doesNotExist())
        .andExpect(jsonPath("$.data.myResult").doesNotExist());
  }

  @Test
  void create_secondForTheSameCourse_returnsConflict() throws Exception {
    create(instructor, courseId).andExpect(status().isCreated());

    create(instructor, courseId)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_EXISTS"));
  }

  @Test
  void create_courseThatCannotBeUsed_returnsUnprocessable() throws Exception {
    UUID unknown = UUID.randomUUID();
    FakeCourseService.UNKNOWN.add(unknown);
    UUID archived = UUID.randomUUID();
    FakeCourseService.INSTRUCTORS.put(archived, instructor.id());
    FakeCourseService.STATUSES.put(archived, "ARCHIVED");
    UUID ofSomebodyElse = UUID.randomUUID();

    for (UUID course : new UUID[] {unknown, archived, ofSomebodyElse}) {
      create(instructor, course)
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_COURSE_INVALID"));
    }
  }

  @Test
  void create_courseServiceDown_returnsUnavailable() throws Exception {
    FakeCourseService.UNREACHABLE.add(courseId);

    create(instructor, courseId)
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.errorCode").value("DEPENDENCY_UNAVAILABLE"));
  }

  @ParameterizedTest
  @CsvSource({"passScore, 0", "passScore, 101", "maxAttempts, 0", "maxAttempts, 11"})
  void create_numberOutOfRange_returnsBadRequest(String field, int value) throws Exception {
    api.post(
            instructor,
            Map.of("courseId", courseId, "title", "Cuối khóa", field, value),
            ASSESSMENTS)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value(field));
  }

  @Test
  void update_draft_changesDetailsOnceForEachVersion() throws Exception {
    Exam exam = fixture.draft(instructor, 1);

    update(instructor, exam, 0)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("Tên mới"))
        .andExpect(jsonPath("$.data.passScore").value(50))
        .andExpect(jsonPath("$.data.maxAttempts").value(2))
        .andExpect(jsonPath("$.data.version").value(1))
        .andExpect(jsonPath("$.data.questions", hasSize(1)));
    update(instructor, exam, 0)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("VERSION_CONFLICT"));
  }

  @Test
  void publish_withQuestions_locksTheAssessment() throws Exception {
    Exam exam = fixture.draft(instructor, 2);

    fixture
        .publish(exam)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
        .andExpect(jsonPath("$.data.publishedAt").isNotEmpty());

    fixture
        .publish(exam)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_LOCKED"));
    update(instructor, exam, 1)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_LOCKED"));
  }

  @Test
  void publish_withoutQuestions_returnsUnprocessable() throws Exception {
    fixture
        .publish(fixture.draft(instructor, 0))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_EMPTY"));
  }

  @Test
  void change_byAnotherInstructor_returnsNotFound() throws Exception {
    Exam exam = fixture.draft(instructor, 1);
    User other = User.random(Role.INSTRUCTOR);

    update(other, exam, 0).andExpect(status().isNotFound());
    api.post(other, null, ASSESSMENTS + "/{id}/publish", exam.id())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_NOT_FOUND"));
    api.get(other, ASSESSMENTS + "/{id}", exam.id()).andExpect(status().isNotFound());
  }

  @Test
  void getById_showsCorrectAnswersToTeachersButNeverToStudents() throws Exception {
    Exam exam = fixture.published(instructor, 2, 70, 3);
    User student = fixture.enrolledStudent(exam);

    for (User teacher : new User[] {instructor, User.random(Role.ADMIN)}) {
      api.get(teacher, ASSESSMENTS + "/{id}", exam.id())
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.questions[1].content").value("Câu 2"))
          .andExpect(jsonPath("$.data.questions[1].options[0].correct").value(true))
          .andExpect(jsonPath("$.data.questions[1].options[1].correct").value(false))
          .andExpect(jsonPath("$.data.myResult").doesNotExist());
    }
    api.get(student, ASSESSMENTS + "/{id}", exam.id())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.questions", hasSize(2)))
        .andExpect(jsonPath("$.data.questions[0].options", hasSize(2)))
        .andExpect(jsonPath("$..correct").isEmpty())
        .andExpect(jsonPath("$.data.myResult.attemptsUsed").value(0))
        .andExpect(jsonPath("$.data.myResult.bestScore").doesNotExist())
        .andExpect(jsonPath("$.data.myResult.passed").value(false));
  }

  @Test
  void getById_studentWithoutAccess_returnsNotFound() throws Exception {
    Exam draft = fixture.draft(instructor, 1);
    Exam open = fixture.published(instructor, 1, 70, 3);
    User cancelled = fixture.enrolledStudent(open);
    fixture.changeStatus(UUID.randomUUID(), open, cancelled, "CANCELLED", 2);

    api.get(fixture.enrolledStudent(draft), ASSESSMENTS + "/{id}", draft.id())
        .andExpect(status().isNotFound());
    api.get(cancelled, ASSESSMENTS + "/{id}", open.id()).andExpect(status().isNotFound());
    api.get(User.random(Role.STUDENT), ASSESSMENTS + "/{id}", open.id())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_NOT_FOUND"));
  }

  @Test
  void search_appliesScopeAndFilters() throws Exception {
    Exam draft = fixture.draft(instructor, 0);
    Exam open = fixture.published(instructor, 2, 70, 3);
    User student = fixture.enrolledStudent(open);
    fixture.changeStatus(UUID.randomUUID(), open, student, "COMPLETED", 2);

    api.get(instructor, ASSESSMENTS + "?sort=createdAt,asc")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data", hasSize(2)))
        .andExpect(jsonPath("$.data[0].id").value(draft.id()))
        .andExpect(jsonPath("$.data[0].questionCount").value(0))
        .andExpect(jsonPath("$.data[1].questionCount").value(2));
    api.get(instructor, ASSESSMENTS + "?status=DRAFT").andExpect(jsonPath("$.data", hasSize(1)));
    api.get(student, ASSESSMENTS)
        .andExpect(jsonPath("$.data", hasSize(1)))
        .andExpect(jsonPath("$.data[0].id").value(open.id()));
    api.get(fixture.enrolledStudent(draft), ASSESSMENTS).andExpect(jsonPath("$.data", hasSize(0)));
    api.get(User.random(Role.ADMIN), ASSESSMENTS + "?courseId=" + draft.courseId())
        .andExpect(jsonPath("$.data", hasSize(1)));
    api.get(instructor, ASSESSMENTS + "?sort=status").andExpect(status().isBadRequest());
  }

  private ResultActions create(User user, UUID course) throws Exception {
    return api.post(user, Map.of("courseId", course, "title", "Cuối khóa"), ASSESSMENTS);
  }

  private ResultActions update(User user, Exam exam, int version) throws Exception {
    return api.put(
        user,
        Map.of("title", "Tên mới", "passScore", 50, "maxAttempts", 2, "version", version),
        ASSESSMENTS + "/{id}",
        exam.id());
  }
}
