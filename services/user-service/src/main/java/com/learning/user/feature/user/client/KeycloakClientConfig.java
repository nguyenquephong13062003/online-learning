package com.learning.user.feature.user.client;

import com.learning.user.common.config.RemoteServiceFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class KeycloakClientConfig {

  @Bean
  KeycloakAdminApi keycloakAdminApi(
      RemoteServiceFactory factory,
      @Value("${learning.services.keycloak-admin-url}") String baseUrl) {
    return factory.create(KeycloakAdminApi.class, baseUrl);
  }
}
