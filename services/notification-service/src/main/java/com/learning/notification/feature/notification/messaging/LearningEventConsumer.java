package com.learning.notification.feature.notification.messaging;

import com.learning.notification.common.config.CorrelationIdFilter;
import com.learning.notification.feature.notification.entity.Notification;
import com.learning.notification.feature.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LearningEventConsumer {

  static final String STATUS_CHANGED = "enrollment.enrollment.status-changed.v1";
  static final String ATTEMPT_GRADED = "assessment.attempt.graded.v1";

  private final NotificationService notificationService;

  @KafkaListener(topics = STATUS_CHANGED)
  void onStatusChanged(EnrollmentStatusMessage message) {
    try (var ignored = MDC.putCloseable(CorrelationIdFilter.MDC_KEY, message.correlationId())) {
      notificationService.deliver(
          message.messageId(),
          Notification.ofEnrollment(
              message.studentId(),
              message.status().getNotificationType(),
              message.courseId(),
              message.courseTitle()));
    }
  }

  @KafkaListener(topics = ATTEMPT_GRADED)
  void onAttemptGraded(AttemptGradedMessage message) {
    try (var ignored = MDC.putCloseable(CorrelationIdFilter.MDC_KEY, message.correlationId())) {
      notificationService.deliver(
          message.messageId(),
          Notification.ofGrade(
              message.studentId(),
              message.courseId(),
              message.courseTitle(),
              message.score(),
              message.passed()));
    }
  }
}
