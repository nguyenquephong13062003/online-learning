package com.learning.assessment.feature.assessment.messaging;

import com.learning.assessment.common.config.CorrelationIdFilter;
import com.learning.assessment.feature.assessment.entity.Attempt;
import com.learning.assessment.feature.assessment.event.AttemptGradedEvent;
import com.learning.assessment.feature.outbox.service.OutboxService;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/** Writes assessment events to the outbox, in the transaction that saves the attempt. */
@Component
@RequiredArgsConstructor
public class AssessmentEventPublisher {

  static final String ATTEMPT_GRADED = "assessment.attempt.graded.v1";

  private final OutboxService outboxService;

  public void graded(Attempt attempt, String courseTitle) {
    outboxService.append(
        ATTEMPT_GRADED,
        attempt.getEnrollmentId().toString(),
        AttemptGradedEvent.of(
            attempt, courseTitle, MDC.get("traceId"), CorrelationIdFilter.currentOrNew()));
  }
}
