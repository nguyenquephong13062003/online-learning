package com.learning.progress.feature.progress.messaging;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

@Configuration(proxyBeanMethods = false)
public class ProgressTopicsConfig {

  private static final int PARTITIONS = 3;
  private static final String DEAD_LETTERS = ".progress-service.dlt";

  /** Topics read here are declared too, so that the services can start in any order. */
  @Bean
  NewTopics progressTopics() {
    return new NewTopics(
        TopicBuilder.name(ProgressEventPublisher.COMPLETED).partitions(PARTITIONS).build(),
        TopicBuilder.name(LearningEventConsumer.COURSE_PUBLISHED).partitions(PARTITIONS).build(),
        TopicBuilder.name(LearningEventConsumer.STATUS_CHANGED).partitions(PARTITIONS).build(),
        TopicBuilder.name(LearningEventConsumer.COURSE_PUBLISHED + DEAD_LETTERS)
            .partitions(1)
            .build(),
        TopicBuilder.name(LearningEventConsumer.STATUS_CHANGED + DEAD_LETTERS)
            .partitions(1)
            .build());
  }
}
