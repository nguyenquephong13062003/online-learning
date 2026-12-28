package com.learning.assessment.support;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.assessment.common.security.Role;
import com.learning.assessment.support.ApiClient.User;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** Sets up assessments through the API and enrollments through Kafka. */
public class AssessmentFixture {

  public static final String ASSESSMENTS = "/api/v1/assessments";
  public static final String STATUS_CHANGED = "enrollment.enrollment.status-changed.v1";

  /** An assessment as the tests need it; every question has its correct option first. */
  public record Exam(User instructor, UUID courseId, String id, List<ExamQuestion> questions) {}

  public record ExamQuestion(String id, String correctOption, String wrongOption) {}

  private final ApiClient api;
  private final KafkaTemplate<Object, Object> kafka;
  private final JdbcClient jdbcClient;

  public AssessmentFixture(
      ApiClient api, KafkaTemplate<Object, Object> kafka, JdbcClient jdbcClient) {
    this.api = api;
    this.kafka = kafka;
    this.jdbcClient = jdbcClient;
  }

  public Exam draft(User instructor, int questionCount) throws Exception {
    return draft(instructor, questionCount, 70, 3);
  }

  public Exam draft(User instructor, int questionCount, int passScore, int maxAttempts)
      throws Exception {
    UUID courseId = UUID.randomUUID();
    FakeCourseService.INSTRUCTORS.put(courseId, instructor.id());
    var created =
        api.post(
                instructor,
                Map.of(
                    "courseId", courseId,
                    "title", "Kiểm tra " + courseId,
                    "passScore", passScore,
                    "maxAttempts", maxAttempts),
                ASSESSMENTS)
            .andExpect(status().isCreated());
    var exam = new Exam(instructor, courseId, api.read(created, "/data/id"), new ArrayList<>());
    for (int i = 1; i <= questionCount; i++) {
      var question =
          api.post(instructor, question("Câu " + i, i), ASSESSMENTS + "/{id}/questions", exam.id())
              .andExpect(status().isCreated());
      exam.questions()
          .add(
              new ExamQuestion(
                  api.read(question, "/data/id"),
                  api.read(question, "/data/options/0/id"),
                  api.read(question, "/data/options/1/id")));
    }
    return exam;
  }

  public Exam published(User instructor, int questionCount, int passScore, int maxAttempts)
      throws Exception {
    Exam exam = draft(instructor, questionCount, passScore, maxAttempts);
    publish(exam).andExpect(status().isOk());
    return exam;
  }

  public ResultActions publish(Exam exam) throws Exception {
    return api.post(exam.instructor(), null, ASSESSMENTS + "/{id}/publish", exam.id());
  }

  public static Map<String, Object> question(String content, int sortOrder) {
    return Map.of("content", content, "sortOrder", sortOrder, "options", options("Đúng", "Sai"));
  }

  /** The first option is the correct one. */
  public static List<Map<String, Object>> options(String... contents) {
    var options = new ArrayList<Map<String, Object>>();
    for (String content : contents) {
      options.add(Map.of("content", content, "correct", options.isEmpty()));
    }
    return options;
  }

  /** Returns once the enrollment is stored. */
  public User enrolledStudent(Exam exam) throws Exception {
    User student = User.random(Role.STUDENT);
    changeStatus(UUID.randomUUID(), exam, student, "ACTIVE", 1);
    return student;
  }

  /** Every student has one enrollment here, so the student's ID also serves as its ID. */
  public void changeStatus(
      UUID messageId, Exam exam, User student, String status, int statusVersion) throws Exception {
    String message =
        EventContract.message(
            STATUS_CHANGED,
            Map.of(
                "messageId",
                messageId,
                "enrollmentId",
                student.id(),
                "courseId",
                exam.courseId(),
                "courseTitle",
                "Khóa " + exam.courseId(),
                "studentId",
                student.id(),
                "studentName",
                student.name(),
                "status",
                status,
                "statusVersion",
                statusVersion));
    kafka.send(STATUS_CHANGED, student.id().toString(), message).get();
    await()
        .atMost(Duration.ofSeconds(20))
        .until(() ->
            jdbcClient
                .sql("select exists(select 1 from processed_messages where message_id = :id)")
                .param("id", messageId)
                .query(Boolean.class)
                .single());
  }

  /** Answers the first questions correctly and all the others wrongly. */
  public static Map<String, Object> answers(Exam exam, int correctCount) {
    var answers = new ArrayList<Map<String, String>>();
    for (ExamQuestion question : exam.questions()) {
      boolean correct = answers.size() < correctCount;
      answers.add(
          answer(question.id(), correct ? question.correctOption() : question.wrongOption()));
    }
    return Map.of("answers", answers);
  }

  public static Map<String, String> answer(String questionId, String optionId) {
    return Map.of("questionId", questionId, "optionId", optionId);
  }

  public ResultActions submit(User student, Exam exam, Object body) throws Exception {
    return submit(student, exam, UUID.randomUUID().toString(), body);
  }

  public ResultActions submit(User student, Exam exam, String key, Object body) throws Exception {
    return api.postWithKey(student, key, body, ASSESSMENTS + "/{id}/attempts", exam.id());
  }
}
