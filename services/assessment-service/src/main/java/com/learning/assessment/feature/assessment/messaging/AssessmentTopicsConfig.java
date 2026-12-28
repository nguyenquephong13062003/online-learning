package com.learning.assessment.feature.assessment.messaging;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

@Configuration(proxyBeanMethods = false)
public class AssessmentTopicsConfig {

  private static final int PARTITIONS = 3;

  /** Topics read here are declared too, so that the services can start in any order. */
  @Bean
  NewTopics assessmentTopics() {
    return new NewTopics(
        TopicBuilder.name(AssessmentEventPublisher.ATTEMPT_GRADED).partitions(PARTITIONS).build(),
        TopicBuilder.name(EnrollmentEventConsumer.STATUS_CHANGED).partitions(PARTITIONS).build(),
        TopicBuilder.name(EnrollmentEventConsumer.STATUS_CHANGED + ".assessment-service.dlt")
            .partitions(1)
            .build());
  }
}
