package com.learning.enrollment.feature.enrollment.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.learning.enrollment.common.exception.BusinessException;
import com.learning.enrollment.feature.enrollment.entity.Enrollment.CourseInfo;
import com.learning.enrollment.feature.enrollment.exception.EnrollmentErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

class EnrollmentTest {

  private static final Instant NOW = Instant.parse("2026-12-28T03:00:00Z");
  private static final Instant LATER = NOW.plusSeconds(60);

  private final Enrollment enrollment =
      Enrollment.create(
          UUID.randomUUID(),
          "Nguyễn Văn An",
          new CourseInfo(UUID.randomUUID(), "Java", UUID.randomUUID()),
          NOW);

  @Test
  void recordResults_lessonsFirst_completesOnTheSecondResult() {
    assertThat(enrollment.recordLessonsCompleted(NOW, NOW)).isFalse();
    assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);

    assertThat(enrollment.recordAssessmentPassed(LATER, LATER)).isTrue();

    assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
    assertThat(enrollment.getCompletedAt()).isEqualTo(LATER);
    assertThat(enrollment.getStatusVersion()).isEqualTo(2);
  }

  @Test
  void recordResults_assessmentFirst_completesOnTheSecondResult() {
    assertThat(enrollment.recordAssessmentPassed(NOW, NOW)).isFalse();
    assertThat(enrollment.recordLessonsCompleted(NOW, LATER)).isTrue();
    assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
  }

  @Test
  void recordAssessmentPassed_secondPass_keepsTheFirstTime() {
    enrollment.recordAssessmentPassed(NOW, NOW);
    enrollment.recordLessonsCompleted(NOW, NOW);

    assertThat(enrollment.recordAssessmentPassed(LATER, LATER)).isFalse();

    assertThat(enrollment.getAssessmentPassedAt()).isEqualTo(NOW);
    assertThat(enrollment.getStatusVersion()).isEqualTo(2);
  }

  @Test
  void enrollAgain_resultsArrivedWhileCancelled_completesAtOnce() {
    enrollment.cancel(NOW);
    assertThat(enrollment.recordLessonsCompleted(NOW, NOW)).isFalse();
    assertThat(enrollment.recordAssessmentPassed(NOW, NOW)).isFalse();
    assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.CANCELLED);

    enrollment.enrollAgain("An", "Java 25", LATER);

    assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
    assertThat(enrollment.getCancelledAt()).isNull();
    assertThat(enrollment.getStatusVersion()).isEqualTo(3);
  }

  @Test
  void statusChanges_fromTheWrongStatus_areRejected() {
    assertRejected(
        () -> enrollment.enrollAgain("An", "Java", NOW), EnrollmentErrorCode.ENROLLMENT_EXISTS);
    enrollment.cancel(NOW);
    assertRejected(() -> enrollment.cancel(NOW), EnrollmentErrorCode.ENROLLMENT_STATUS_CONFLICT);
  }

  private static void assertRejected(ThrowingCallable action, EnrollmentErrorCode expected) {
    assertThatThrownBy(action)
        .isInstanceOfSatisfying(
            BusinessException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(expected));
  }
}
