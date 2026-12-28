package com.learning.enrollment.feature.enrollment.service;

import com.learning.enrollment.common.exception.BusinessException;
import com.learning.enrollment.common.persistence.ProcessedMessages;
import com.learning.enrollment.feature.enrollment.entity.Enrollment;
import com.learning.enrollment.feature.enrollment.exception.EnrollmentErrorCode;
import com.learning.enrollment.feature.enrollment.messaging.AttemptGradedMessage;
import com.learning.enrollment.feature.enrollment.messaging.CourseProgressCompletedMessage;
import com.learning.enrollment.feature.enrollment.messaging.EnrollmentEventPublisher;
import com.learning.enrollment.feature.enrollment.repository.EnrollmentRepository;
import java.time.Clock;
import java.util.UUID;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Completes an enrollment once every lesson is done and the assessment is passed, in any order.
 *
 * <p>Called only by the message consumers, so there is no user whose role could be checked.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentCompletionService {

  private final EnrollmentRepository enrollmentRepository;
  private final EnrollmentEventPublisher eventPublisher;
  private final ProcessedMessages processedMessages;
  private final Clock clock;

  @Transactional
  public void recordLessonsCompleted(CourseProgressCompletedMessage message) {
    record(
        message.messageId(),
        message.enrollmentId(),
        enrollment -> enrollment.recordLessonsCompleted(message.completedAt(), clock.instant()));
  }

  @Transactional
  public void recordAssessmentPassed(AttemptGradedMessage message) {
    record(
        message.messageId(),
        message.enrollmentId(),
        enrollment -> enrollment.recordAssessmentPassed(message.submittedAt(), clock.instant()));
  }

  private void record(UUID messageId, UUID enrollmentId, Predicate<Enrollment> change) {
    if (!processedMessages.markIfNew(messageId)) {
      log.info("Message {} was already handled", messageId);
      return;
    }
    Enrollment enrollment =
        enrollmentRepository
            .findForChange(enrollmentId)
            .orElseThrow(() -> new BusinessException(EnrollmentErrorCode.ENROLLMENT_NOT_FOUND));
    if (change.test(enrollment)) {
      eventPublisher.statusChanged(enrollment);
      log.info("Enrollment {} completed", enrollmentId);
    }
  }
}
