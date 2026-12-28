package com.learning.course.feature.course.messaging;

import com.learning.course.common.config.CorrelationIdFilter;
import com.learning.course.feature.course.service.EnrollmentSnapshotService;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EnrollmentStatusConsumer {

  static final String STATUS_CHANGED = "enrollment.enrollment.status-changed.v1";

  private final EnrollmentSnapshotService enrollmentSnapshotService;

  @KafkaListener(topics = STATUS_CHANGED)
  void onStatusChanged(EnrollmentStatusMessage message) {
    try (var ignored = MDC.putCloseable(CorrelationIdFilter.MDC_KEY, message.correlationId())) {
      enrollmentSnapshotService.apply(message);
    }
  }
}
