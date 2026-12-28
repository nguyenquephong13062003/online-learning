package com.learning.progress.feature.progress.messaging;

import com.learning.progress.common.config.CorrelationIdFilter;
import com.learning.progress.feature.progress.service.ProgressSetupService;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LearningEventConsumer {

  static final String COURSE_PUBLISHED = "course.course.published.v1";
  static final String STATUS_CHANGED = "enrollment.enrollment.status-changed.v1";

  private final ProgressSetupService progressSetupService;

  @KafkaListener(topics = COURSE_PUBLISHED)
  void onCoursePublished(CoursePublishedMessage message) {
    try (var ignored = MDC.putCloseable(CorrelationIdFilter.MDC_KEY, message.correlationId())) {
      progressSetupService.saveLessons(message);
    }
  }

  @KafkaListener(topics = STATUS_CHANGED)
  void onStatusChanged(EnrollmentStatusMessage message) {
    try (var ignored = MDC.putCloseable(CorrelationIdFilter.MDC_KEY, message.correlationId())) {
      progressSetupService.applyEnrollment(message);
    }
  }
}
