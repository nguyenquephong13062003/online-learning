package com.learning.course.feature.course.messaging;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

@Configuration(proxyBeanMethods = false)
public class CourseTopicsConfig {

  private static final int PARTITIONS = 3;
  private static final String DEAD_LETTERS = ".course-service.dlt";

  /** Topics read here are declared too, so that the services can start in any order. */
  @Bean
  NewTopics courseTopics() {
    return new NewTopics(
        TopicBuilder.name(CourseEventPublisher.PUBLISHED).partitions(PARTITIONS).build(),
        TopicBuilder.name(EnrollmentStatusConsumer.STATUS_CHANGED).partitions(PARTITIONS).build(),
        TopicBuilder.name(EnrollmentStatusConsumer.STATUS_CHANGED + DEAD_LETTERS)
            .partitions(1)
            .build());
  }
}
