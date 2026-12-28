package com.learning.course.feature.course.messaging;

import com.learning.course.common.config.CorrelationIdFilter;
import com.learning.course.feature.course.entity.Course;
import com.learning.course.feature.course.event.CoursePublishedEvent;
import com.learning.course.feature.outbox.service.OutboxService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/** Writes course events to the outbox, in the transaction that changes the course. */
@Component
@RequiredArgsConstructor
public class CourseEventPublisher {

  static final String PUBLISHED = "course.course.published.v1";

  private final OutboxService outboxService;

  public void published(Course course, List<UUID> lessonIds) {
    outboxService.append(
        PUBLISHED,
        course.getId().toString(),
        CoursePublishedEvent.of(
            course, lessonIds, MDC.get("traceId"), CorrelationIdFilter.currentOrNew()));
  }
}
