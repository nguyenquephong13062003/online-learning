package com.learning.progress.feature.progress.messaging;

import com.learning.progress.common.config.CorrelationIdFilter;
import com.learning.progress.feature.outbox.service.OutboxService;
import com.learning.progress.feature.progress.entity.CourseProgress;
import com.learning.progress.feature.progress.event.CourseProgressCompletedEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/** Writes progress events to the outbox, in the transaction that changes the progress. */
@Component
@RequiredArgsConstructor
public class ProgressEventPublisher {

  static final String COMPLETED = "progress.course-progress.completed.v1";

  private final OutboxService outboxService;

  public void completed(CourseProgress progress) {
    outboxService.append(
        COMPLETED,
        progress.getEnrollmentId().toString(),
        CourseProgressCompletedEvent.of(
            progress, MDC.get("traceId"), CorrelationIdFilter.currentOrNew()));
  }
}
