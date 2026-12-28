package com.learning.enrollment.feature.enrollment.messaging;

import com.learning.enrollment.common.config.CorrelationIdFilter;
import com.learning.enrollment.feature.enrollment.entity.Enrollment;
import com.learning.enrollment.feature.enrollment.event.EnrollmentStatusChangedEvent;
import com.learning.enrollment.feature.outbox.service.OutboxService;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/** Writes enrollment events to the outbox, in the transaction that changes the enrollment. */
@Component
@RequiredArgsConstructor
public class EnrollmentEventPublisher {

  static final String STATUS_CHANGED = "enrollment.enrollment.status-changed.v1";

  private final OutboxService outboxService;
  private final Clock clock;

  public void statusChanged(Enrollment enrollment) {
    outboxService.append(
        STATUS_CHANGED,
        enrollment.getId().toString(),
        EnrollmentStatusChangedEvent.of(
            enrollment, clock.instant(), MDC.get("traceId"), CorrelationIdFilter.currentOrNew()));
  }
}
