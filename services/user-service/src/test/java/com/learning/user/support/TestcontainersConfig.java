package com.learning.user.support;

import java.time.Duration;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

  /** Generated for each run, because even a test password does not belong in the repository. */
  static final String DEMO_PASSWORD = UUID.randomUUID().toString();

  private static final String CLIENT_SECRET = UUID.randomUUID().toString();
  private static final int HTTP_PORT = 8080;

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgres() {
    return new PostgreSQLContainer("postgres:18-alpine");
  }

  /** Runs the same realm file that is deployed, so its groups and permissions are tested too. */
  @Bean
  GenericContainer<?> keycloak() {
    return new GenericContainer<>("keycloak/keycloak:26.4")
        .withCommand("start-dev", "--import-realm")
        .withCopyFileToContainer(
            MountableFile.forHostPath("../../deploy/keycloak/learning-realm.json"),
            "/opt/keycloak/data/import/learning-realm.json")
        .withEnv("KC_HEALTH_ENABLED", "true")
        .withEnv("USER_CLIENT_SECRET", CLIENT_SECRET)
        .withEnv("ENROLLMENT_CLIENT_SECRET", CLIENT_SECRET)
        .withEnv("ASSESSMENT_CLIENT_SECRET", CLIENT_SECRET)
        .withEnv("DEMO_USER_PASSWORD", DEMO_PASSWORD)
        .withExposedPorts(HTTP_PORT)
        .waitingFor(
            Wait.forHttp("/realms/learning")
                .forPort(HTTP_PORT)
                .withStartupTimeout(Duration.ofMinutes(3)));
  }

  @Bean
  DynamicPropertyRegistrar keycloakProperties(GenericContainer<?> keycloak) {
    return registry -> {
      String url = "http://" + keycloak.getHost() + ":" + keycloak.getMappedPort(HTTP_PORT);
      String realm = url + "/realms/learning";
      registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> realm);
      registry.add(
          "spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
          () -> realm + "/protocol/openid-connect/certs");
      registry.add(
          "spring.security.oauth2.client.provider.keycloak.token-uri",
          () -> realm + "/protocol/openid-connect/token");
      registry.add(
          "spring.security.oauth2.client.registration.learning-internal.client-secret",
          () -> CLIENT_SECRET);
      registry.add("learning.services.keycloak-admin-url", () -> url + "/admin/realms/learning");
    };
  }
}
