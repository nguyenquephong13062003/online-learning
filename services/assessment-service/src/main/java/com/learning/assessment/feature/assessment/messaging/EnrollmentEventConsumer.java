package com.learning.assessment.feature.assessment.messaging;

import com.learning.assessment.common.config.CorrelationIdFilter;
import com.learning.assessment.feature.assessment.service.EnrollmentSnapshotService;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EnrollmentEventConsumer {

  static final String STATUS_CHANGED = "enrollment.enrollment.status-changed.v1";

  private final EnrollmentSnapshotService enrollmentSnapshotService;

  @KafkaListener(topics = STATUS_CHANGED)
  void onStatusChanged(EnrollmentStatusMessage message) {
    try (var ignored = MDC.putCloseable(CorrelationIdFilter.MDC_KEY, message.correlationId())) {
      enrollmentSnapshotService.apply(message);
    }
  }
}
