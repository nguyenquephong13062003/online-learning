package com.learning.assessment.feature.assessment.controller;

import static com.learning.assessment.support.AssessmentFixture.ASSESSMENTS;
import static com.learning.assessment.support.AssessmentFixture.answer;
import static com.learning.assessment.support.AssessmentFixture.answers;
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
import com.learning.assessment.support.IntegrationTest;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class AttemptControllerIT {

  private static final String ATTEMPTS = "/api/v1/attempts";

  private final User instructor = User.random(Role.INSTRUCTOR);

  private final ApiClient api;
  private final AssessmentFixture fixture;

  AttemptControllerIT(@Autowired ApiClient api, @Autowired AssessmentFixture fixture) {
    this.api = api;
    this.fixture = fixture;
  }

  @Test
  void submit_gradesAndCountsAttempts() throws Exception {
    Exam exam = fixture.published(instructor, 3, 66, 3);
    User student = fixture.enrolledStudent(exam);

    fixture
        .submit(student, exam, answers(exam, 1))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.attemptNumber").value(1))
        .andExpect(jsonPath("$.data.score").value(33.33))
        .andExpect(jsonPath("$.data.passed").value(false));
    var second = fixture.submit(student, exam, answers(exam, 2));
    second
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", endsWith(api.read(second, "/data/id"))))
        .andExpect(jsonPath("$.data.attemptNumber").value(2))
        .andExpect(jsonPath("$.data.score").value(66.67))
        .andExpect(jsonPath("$.data.correctCount").value(2))
        .andExpect(jsonPath("$.data.totalQuestions").value(3))
        .andExpect(jsonPath("$.data.passScore").value(66))
        .andExpect(jsonPath("$.data.passed").value(true))
        .andExpect(jsonPath("$.data.studentName").value(student.name()))
        .andExpect(jsonPath("$.data.courseId").value(exam.courseId().toString()))
        .andExpect(jsonPath("$.data.answers", hasSize(3)))
        .andExpect(jsonPath("$..correct").isEmpty());

    api.get(student, ASSESSMENTS + "/{id}", exam.id())
        .andExpect(jsonPath("$.data.myResult.attemptsUsed").value(2))
        .andExpect(jsonPath("$.data.myResult.bestScore").value(66.67))
        .andExpect(jsonPath("$.data.myResult.passed").value(true));
  }

  @Test
  void submit_unansweredQuestion_countsAsWrong() throws Exception {
    Exam exam = fixture.published(instructor, 2, 50, 3);
    User student = fixture.enrolledStudent(exam);
    var first = exam.questions().getFirst();

    fixture
        .submit(
            student, exam, Map.of("answers", List.of(answer(first.id(), first.correctOption()))))
        .andExpect(jsonPath("$.data.score").value(50.0))
        .andExpect(jsonPath("$.data.totalQuestions").value(2))
        .andExpect(jsonPath("$.data.answers", hasSize(1)))
        .andExpect(jsonPath("$.data.passed").value(true));
  }

  @Test
  void submit_sameKeyAgain_returnsTheFirstResultWithoutUsingAnAttempt() throws Exception {
    Exam exam = fixture.published(instructor, 2, 70, 1);
    User student = fixture.enrolledStudent(exam);
    var body = answers(exam, 1);
    String id = api.read(fixture.submit(student, exam, "nop-bai-1", body), "/data/id");

    // The answers may come in another order; they are still the same submission.
    fixture
        .submit(
            student,
            exam,
            "nop-bai-1",
            Map.of("answers", ((List<?>) body.get("answers")).reversed()))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.id").value(id))
        .andExpect(jsonPath("$.data.score").value(50.0));
    fixture
        .submit(student, exam, "nop-bai-1", answers(exam, 2))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("IDEMPOTENCY_KEY_REUSED"));
    api.get(student, ATTEMPTS).andExpect(jsonPath("$.data", hasSize(1)));
  }

  @Test
  void submit_noAttemptLeft_returnsUnprocessable() throws Exception {
    Exam exam = fixture.published(instructor, 1, 70, 1);
    User student = fixture.enrolledStudent(exam);
    fixture.submit(student, exam, answers(exam, 0)).andExpect(status().isCreated());

    fixture
        .submit(student, exam, answers(exam, 1))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.errorCode").value("ATTEMPT_LIMIT_REACHED"));
  }

  @Test
  void submit_answerThatDoesNotFit_returnsUnprocessableAndUsesNoAttempt() throws Exception {
    Exam exam = fixture.published(instructor, 2, 70, 1);
    User student = fixture.enrolledStudent(exam);
    var first = exam.questions().getFirst();
    var second = exam.questions().getLast();
    var valid = answer(first.id(), first.correctOption());

    for (List<Map<String, String>> invalid :
        List.of(
            List.of(valid, answer(first.id(), first.wrongOption())),
            List.of(answer(first.id(), second.correctOption())),
            List.of(answer(first.id(), UUID.randomUUID().toString())))) {
      fixture
          .submit(student, exam, Map.of("answers", invalid))
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.errorCode").value("ATTEMPT_ANSWER_INVALID"));
    }
    fixture.submit(student, exam, answers(exam, 2)).andExpect(status().isCreated());
  }

  @Test
  void submit_invalidRequest_returnsBadRequest() throws Exception {
    Exam exam = fixture.published(instructor, 1, 70, 3);
    User student = fixture.enrolledStudent(exam);
    String uri = ASSESSMENTS + "/{id}/attempts";

    api.post(student, answers(exam, 1), uri, exam.id()).andExpect(status().isBadRequest());
    fixture
        .submit(student, exam, "k".repeat(101), answers(exam, 1))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("idempotencyKey"));
    fixture
        .submit(student, exam, Map.of("answers", List.of()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("answers"));
    fixture
        .submit(
            student,
            exam,
            Map.of("answers", Collections.nCopies(101, answer(exam.id(), exam.id()))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void submit_withoutAccess_returnsNotFound() throws Exception {
    Exam draft = fixture.draft(instructor, 1);
    Exam open = fixture.published(instructor, 1, 70, 3);
    User cancelled = fixture.enrolledStudent(open);
    fixture.changeStatus(UUID.randomUUID(), open, cancelled, "CANCELLED", 2);

    fixture
        .submit(fixture.enrolledStudent(draft), draft, answers(draft, 1))
        .andExpect(status().isNotFound());
    fixture.submit(cancelled, open, answers(open, 1)).andExpect(status().isNotFound());
    fixture
        .submit(User.random(Role.STUDENT), open, answers(open, 1))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_NOT_FOUND"));
  }

  @Test
  void getById_showsCorrectnessToTeachersOnly() throws Exception {
    Exam exam = fixture.published(instructor, 2, 70, 3);
    User student = fixture.enrolledStudent(exam);
    String id = api.read(fixture.submit(student, exam, answers(exam, 1)), "/data/id");

    api.get(student, ATTEMPTS + "/{id}", id)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.answers", hasSize(2)))
        .andExpect(jsonPath("$..correct").isEmpty());
    for (User teacher : new User[] {instructor, User.random(Role.ADMIN)}) {
      api.get(teacher, ATTEMPTS + "/{id}", id)
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.answers[0].correct").value(true))
          .andExpect(jsonPath("$.data.answers[1].correct").value(false));
    }
    for (User refused : new User[] {User.random(Role.STUDENT), User.random(Role.INSTRUCTOR)}) {
      api.get(refused, ATTEMPTS + "/{id}", id)
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.errorCode").value("ATTEMPT_NOT_FOUND"));
    }
  }

  @Test
  void search_appliesScopeAndFilters() throws Exception {
    Exam exam = fixture.published(instructor, 2, 70, 3);
    User student = fixture.enrolledStudent(exam);
    User classmate = fixture.enrolledStudent(exam);
    fixture.submit(student, exam, answers(exam, 1));
    fixture.submit(student, exam, answers(exam, 2));
    fixture.submit(classmate, exam, answers(exam, 0));

    api.get(instructor, ATTEMPTS + "?sort=score,desc&assessmentId=" + exam.id())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data", hasSize(3)))
        .andExpect(jsonPath("$.data[0].score").value(100.0))
        .andExpect(jsonPath("$.data[0].courseId").value(exam.courseId().toString()))
        .andExpect(jsonPath("$.data[2].studentName").value(classmate.name()));
    api.get(instructor, ATTEMPTS + "?passed=true").andExpect(jsonPath("$.data", hasSize(1)));
    api.get(student, ATTEMPTS).andExpect(jsonPath("$.data", hasSize(2)));
    api.get(student, ATTEMPTS + "?studentId=" + classmate.id())
        .andExpect(jsonPath("$.data", hasSize(0)));
    api.get(User.random(Role.ADMIN), ATTEMPTS + "?courseId=" + exam.courseId())
        .andExpect(jsonPath("$.meta.totalElements").value(3));
    api.get(User.random(Role.INSTRUCTOR), ATTEMPTS).andExpect(jsonPath("$.data", hasSize(0)));
    api.get(student, ATTEMPTS + "?sort=passed").andExpect(status().isBadRequest());
  }
}
