package com.learning.assessment.feature.assessment.controller;

import static com.learning.assessment.support.AssessmentFixture.ASSESSMENTS;
import static com.learning.assessment.support.AssessmentFixture.options;
import static com.learning.assessment.support.AssessmentFixture.question;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class QuestionControllerIT {

  private static final String QUESTIONS = "/api/v1/questions";

  private final User instructor = User.random(Role.INSTRUCTOR);

  private final ApiClient api;
  private final AssessmentFixture fixture;
  private final JdbcClient jdbcClient;

  QuestionControllerIT(
      @Autowired ApiClient api,
      @Autowired AssessmentFixture fixture,
      @Autowired JdbcClient jdbcClient) {
    this.api = api;
    this.fixture = fixture;
    this.jdbcClient = jdbcClient;
  }

  @Test
  void add_validQuestion_returnsItWithTheCorrectOption() throws Exception {
    Exam exam = fixture.draft(instructor, 0);

    var added = add(instructor, exam, question("JVM là gì?", 1));

    added
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", endsWith(api.read(added, "/data/id"))))
        .andExpect(jsonPath("$.data.content").value("JVM là gì?"))
        .andExpect(jsonPath("$.data.options[0].content").value("Đúng"))
        .andExpect(jsonPath("$.data.options[0].correct").value(true))
        .andExpect(jsonPath("$.data.options[1].correct").value(false));
  }

  @Test
  void add_wrongOptions_returnsBadRequest() throws Exception {
    Exam exam = fixture.draft(instructor, 0);
    Map<String, Object> correct = Map.of("content", "A", "correct", true);
    Map<String, Object> wrong = Map.of("content", "B", "correct", false);

    for (List<Map<String, Object>> options :
        List.of(
            List.of(correct),
            List.of(wrong, wrong),
            List.of(correct, correct),
            List.of(correct, wrong, wrong, wrong, wrong, wrong, wrong))) {
      add(instructor, exam, Map.of("content", "Câu 1", "sortOrder", 1, "options", options))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.errors[0].field").value("options"));
    }
  }

  @Test
  void add_moreThanOneHundred_returnsUnprocessable() throws Exception {
    Exam exam = fixture.draft(instructor, 0);
    jdbcClient
        .sql(
            """
            insert into questions
              (id, assessment_id, content, sort_order, created_at, updated_at, version)
            select gen_random_uuid(), :assessmentId, 'Câu ' || i, i, now(), now(), 0
            from generate_series(1, 99) i
            """)
        .param("assessmentId", UUID.fromString(exam.id()))
        .update();

    add(instructor, exam, question("Câu 100", 100)).andExpect(status().isCreated());
    add(instructor, exam, question("Câu 101", 101))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.errorCode").value("QUESTION_LIMIT_REACHED"));
  }

  @Test
  void update_replacesEveryOptionAndRaisesTheVersion() throws Exception {
    Exam exam = fixture.draft(instructor, 1);
    String id = exam.questions().getFirst().id();

    // Only the options differ, and an older copy must still be refused afterwards.
    update(instructor, id, options("Mới 1", "Mới 2", "Mới 3"), 0)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.version").value(1))
        .andExpect(jsonPath("$.data.options", hasSize(3)))
        .andExpect(jsonPath("$.data.options[0].content").value("Mới 1"));
    api.get(instructor, ASSESSMENTS + "/{id}", exam.id())
        .andExpect(jsonPath("$.data.questions[0].version").value(1))
        .andExpect(jsonPath("$.data.questions[0].options", hasSize(3)));
    update(instructor, id, options("Cũ 1", "Cũ 2"), 0)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode").value("VERSION_CONFLICT"));
  }

  @Test
  void delete_removesTheQuestion() throws Exception {
    Exam exam = fixture.draft(instructor, 2);

    api.delete(instructor, QUESTIONS + "/{id}", exam.questions().getFirst().id())
        .andExpect(status().isNoContent());

    api.get(instructor, ASSESSMENTS + "/{id}", exam.id())
        .andExpect(jsonPath("$.data.questions", hasSize(1)))
        .andExpect(jsonPath("$.data.questions[0].content").value("Câu 2"));
  }

  @Test
  void change_afterPublishing_returnsConflict() throws Exception {
    Exam exam = fixture.published(instructor, 1, 70, 3);
    String id = exam.questions().getFirst().id();

    for (ResultActions refused :
        List.of(
            add(instructor, exam, question("Câu 2", 2)),
            update(instructor, id, options("A", "B"), 0),
            api.delete(instructor, QUESTIONS + "/{id}", id))) {
      refused
          .andExpect(status().isConflict())
          .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_LOCKED"));
    }
  }

  @Test
  void change_byAnotherInstructor_returnsNotFound() throws Exception {
    Exam exam = fixture.draft(instructor, 1);
    String id = exam.questions().getFirst().id();
    User other = User.random(Role.INSTRUCTOR);

    add(other, exam, question("Câu 2", 2))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("ASSESSMENT_NOT_FOUND"));
    update(other, id, options("A", "B"), 0)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("QUESTION_NOT_FOUND"));
    api.delete(other, QUESTIONS + "/{id}", id)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errorCode").value("QUESTION_NOT_FOUND"));
  }

  private ResultActions add(User user, Exam exam, Object body) throws Exception {
    return api.post(user, body, ASSESSMENTS + "/{id}/questions", exam.id());
  }

  private ResultActions update(User user, String id, List<Map<String, Object>> options, int version)
      throws Exception {
    return api.put(
        user,
        Map.of("content", "Câu 1", "sortOrder", 1, "options", options, "version", version),
        QUESTIONS + "/{id}",
        id);
  }
}
