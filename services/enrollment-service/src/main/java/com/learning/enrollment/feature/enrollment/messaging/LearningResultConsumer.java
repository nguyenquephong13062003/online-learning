package com.learning.enrollment.feature.enrollment.messaging;

import com.learning.enrollment.common.config.CorrelationIdFilter;
import com.learning.enrollment.feature.enrollment.service.EnrollmentCompletionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Receives the two results that together complete a course. */
@Component
@RequiredArgsConstructor
public class LearningResultConsumer {

  static final String PROGRESS_COMPLETED = "progress.course-progress.completed.v1";
  static final String ATTEMPT_GRADED = "assessment.attempt.graded.v1";

  private final EnrollmentCompletionService enrollmentCompletionService;

  @KafkaListener(topics = PROGRESS_COMPLETED)
  void onProgressCompleted(CourseProgressCompletedMessage message) {
    try (var ignored = MDC.putCloseable(CorrelationIdFilter.MDC_KEY, message.correlationId())) {
      enrollmentCompletionService.recordLessonsCompleted(message);
    }
  }

  @KafkaListener(topics = ATTEMPT_GRADED)
  void onAttemptGraded(AttemptGradedMessage message) {
    if (!message.passed()) {
      return;
    }
    try (var ignored = MDC.putCloseable(CorrelationIdFilter.MDC_KEY, message.correlationId())) {
      enrollmentCompletionService.recordAssessmentPassed(message);
    }
  }
}
