package com.learning.assessment.feature.assessment.messaging;

import static com.learning.assessment.support.AssessmentFixture.ASSESSMENTS;
import static com.learning.assessment.support.AssessmentFixture.answers;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.assessment.common.security.Role;
import com.learning.assessment.feature.outbox.service.OutboxService;
import com.learning.assessment.support.ApiClient;
import com.learning.assessment.support.ApiClient.User;
import com.learning.assessment.support.AssessmentFixture;
import com.learning.assessment.support.AssessmentFixture.Exam;
import com.learning.assessment.support.EventContract;
import com.learning.assessment.support.IntegrationTest;
import com.learning.assessment.support.TopicReader;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

@IntegrationTest
class AssessmentMessagingIT {

  private final User instructor = User.random(Role.INSTRUCTOR);

  private final ApiClient api;
  private final AssessmentFixture fixture;
  private final OutboxService outboxService;
  private final TopicReader topicReader;

  AssessmentMessagingIT(
      @Autowired ApiClient api,
      @Autowired AssessmentFixture fixture,
      @Autowired OutboxService outboxService,
      @Autowired TopicReader topicReader) {
    this.api = api;
    this.fixture = fixture;
    this.outboxService = outboxService;
    this.topicReader = topicReader;
  }

  @Test
  void gradedAttempt_isPublishedAsTheContractSays() throws Exception {
    Exam exam = fixture.published(instructor, 2, 70, 3);
    User student = fixture.enrolledStudent(exam);
    String attemptId = api.read(fixture.submit(student, exam, answers(exam, 1)), "/data/id");
    while (outboxService.publishWaiting() > 0) {
      // Other tests leave messages behind, and each run sends at most one batch.
    }

    JsonNode event =
        topicReader
            .read(AssessmentEventPublisher.ATTEMPT_GRADED, student.id().toString(), 1)
            .getFirst();
    assertThat(Set.copyOf(event.propertyNames()))
        .containsAll(EventContract.requiredFields(AssessmentEventPublisher.ATTEMPT_GRADED))
        .isSubsetOf(EventContract.allFields(AssessmentEventPublisher.ATTEMPT_GRADED));
    assertThat(event.get("attemptId").asString()).isEqualTo(attemptId);
    assertThat(event.get("enrollmentId").asString()).isEqualTo(student.id().toString());
    assertThat(event.get("courseTitle").asString()).isEqualTo("Khóa " + exam.courseId());
    assertThat(event.get("score").decimalValue()).isEqualByComparingTo(new BigDecimal("50"));
    assertThat(event.get("passed").asBoolean()).isFalse();
  }

  @Test
  void repeatedAndLateEnrollmentChanges_areIgnored() throws Exception {
    Exam exam = fixture.published(instructor, 1, 70, 3);
    User student = User.random(Role.STUDENT);
    UUID first = UUID.randomUUID();
    fixture.changeStatus(first, exam, student, "ACTIVE", 1);
    fixture.changeStatus(first, exam, student, "ACTIVE", 1);
    fixture.changeStatus(UUID.randomUUID(), exam, student, "ACTIVE", 3);
    fixture.changeStatus(UUID.randomUUID(), exam, student, "CANCELLED", 2);

    api.get(student, ASSESSMENTS + "/{id}", exam.id()).andExpect(status().isOk());
  }
}
