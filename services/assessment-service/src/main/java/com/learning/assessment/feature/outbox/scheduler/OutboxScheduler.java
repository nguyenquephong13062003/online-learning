package com.learning.assessment.feature.outbox.scheduler;

import com.learning.assessment.feature.outbox.service.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxScheduler {

  private final OutboxService outboxService;

  @Scheduled(fixedDelayString = "${learning.jobs.outbox-delay}")
  void publishWaiting() {
    outboxService.publishWaiting();
  }
}
