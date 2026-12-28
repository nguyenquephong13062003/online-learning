package com.learning.enrollment.feature.enrollment.client;

import com.learning.enrollment.common.config.RemoteServiceFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class CourseClientConfig {

  @Bean
  CourseApi courseApi(
      RemoteServiceFactory factory, @Value("${learning.services.course-url}") String baseUrl) {
    return factory.create(CourseApi.class, baseUrl);
  }
}
