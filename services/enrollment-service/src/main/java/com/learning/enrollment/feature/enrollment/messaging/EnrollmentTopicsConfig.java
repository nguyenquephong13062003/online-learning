package com.learning.enrollment.feature.enrollment.messaging;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

@Configuration(proxyBeanMethods = false)
public class EnrollmentTopicsConfig {

  private static final int PARTITIONS = 3;
  private static final String DEAD_LETTERS = ".enrollment-service.dlt";

  /** Topics read here are declared too, so that the services can start in any order. */
  @Bean
  NewTopics enrollmentTopics() {
    return new NewTopics(
        TopicBuilder.name(EnrollmentEventPublisher.STATUS_CHANGED).partitions(PARTITIONS).build(),
        TopicBuilder.name(LearningResultConsumer.PROGRESS_COMPLETED).partitions(PARTITIONS).build(),
        TopicBuilder.name(LearningResultConsumer.ATTEMPT_GRADED).partitions(PARTITIONS).build(),
        TopicBuilder.name(LearningResultConsumer.PROGRESS_COMPLETED + DEAD_LETTERS)
            .partitions(1)
            .build(),
        TopicBuilder.name(LearningResultConsumer.ATTEMPT_GRADED + DEAD_LETTERS)
            .partitions(1)
            .build());
  }
}
