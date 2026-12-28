package com.learning.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import reactor.core.publisher.Mono;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"RATE_LIMIT_PER_SECOND=1", "RATE_LIMIT_BURST=5", "GATEWAY_RESPONSE_TIMEOUT=1s"})
@AutoConfigureWebTestClient
@Import(GatewayRoutingIT.RedisConfig.class)
class GatewayRoutingIT {

  private static final HttpServer COURSES = startCourseService();
  private static final AtomicReference<String> RECEIVED_CORRELATION_ID = new AtomicReference<>();

  @Autowired private WebTestClient client;
  @MockitoBean private ReactiveJwtDecoder jwtDecoder;

  @DynamicPropertySource
  static void serviceUrls(DynamicPropertyRegistry registry) {
    registry.add("COURSE_SERVICE_URL", () -> "http://localhost:" + COURSES.getAddress().getPort());
    for (String stopped : List.of("USER", "ENROLLMENT", "PROGRESS", "ASSESSMENT", "NOTIFICATION")) {
      registry.add(stopped + "_SERVICE_URL", () -> "http://localhost:1");
    }
  }

  @BeforeEach
  void acceptAnyTokenExceptBad() {
    given(jwtDecoder.decode(any()))
        .willAnswer(call -> {
          String token = call.getArgument(0);
          return "bad".equals(token)
              ? Mono.error(new BadJwtException("bad"))
              : Mono.just(Jwt.withTokenValue(token).header("alg", "none").subject(token).build());
        });
  }

  @AfterAll
  static void stopCourseService() {
    COURSES.stop(0);
  }

  @Test
  void request_toKnownRoute_isForwardedWithCorrelationId() {
    get("/api/v1/courses", newUser(), "demo-7")
        .expectStatus()
        .isOk()
        .expectHeader()
        .valueEquals("X-Correlation-Id", "demo-7")
        .expectBody(String.class)
        .isEqualTo("course");

    assertThat(RECEIVED_CORRELATION_ID).hasValue("demo-7");
  }

  @Test
  void request_withBadToken_isRejectedByTheGateway() {
    get("/api/v1/courses", "bad", "demo-8")
        .expectStatus()
        .isUnauthorized()
        .expectHeader()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("UNAUTHENTICATED");
  }

  @Test
  void request_withoutToken_isRejectedByTheGateway() {
    client.get().uri("/api/v1/courses").exchange().expectStatus().isUnauthorized();
  }

  @Test
  void request_toUnknownPath_isNotRouted() {
    get("/api/v1/unknown", newUser(), "demo-13")
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("RESOURCE_NOT_FOUND");
  }

  /** Only course-service runs here, so its paths answer and those of the others are unavailable. */
  @ParameterizedTest
  @ValueSource(strings = {"user", "course", "enrollment", "progress", "assessment", "notification"})
  void request_toEveryPublishedPath_reachesItsService(String service) throws IOException {
    Path contract = Path.of("../contracts/" + service + "-service/openapi.yaml");
    List<String> paths =
        Files.readAllLines(contract).stream()
            .filter(line -> line.startsWith("  /api/v1/"))
            .map(line -> line.strip().replace(":", "").replaceAll("\\{[^}]+}", "some-id"))
            .toList();

    assertThat(paths).isNotEmpty();
    for (String path : paths) {
      assertThat(get(path, newUser(), "demo-14").returnResult(String.class).getStatus().value())
          .as(path)
          .isEqualTo("course".equals(service) ? 200 : 503);
    }
  }

  @Test
  void request_toStoppedService_returnsServiceUnavailable() {
    get("/api/v1/users", newUser(), "demo-9")
        .expectStatus()
        .isEqualTo(503)
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("DEPENDENCY_UNAVAILABLE");
  }

  @Test
  void request_toSlowService_returnsServiceUnavailable() {
    get("/api/v1/courses/slow", newUser(), "demo-10")
        .expectStatus()
        .isEqualTo(503)
        .expectBody()
        .jsonPath("$.errorCode")
        .isEqualTo("DEPENDENCY_UNAVAILABLE");
  }

  @Test
  void request_aboveTheLimit_isRejectedForThatUserOnly() {
    String busyUser = newUser();
    int rejected = 0;
    for (int i = 0; i < 12; i++) {
      var result =
          get("/api/v1/courses", busyUser, "demo-11").expectBody(String.class).returnResult();
      if (result.getStatus().value() == 429) {
        rejected++;
      }
    }

    assertThat(rejected).isPositive();
    get("/api/v1/courses", newUser(), "demo-12").expectStatus().isOk();
  }

  @Test
  void preflight_fromUnknownOrigin_isForbidden() {
    preflight("https://evil.example").expectStatus().isForbidden();
    preflight("http://localhost:3000").expectStatus().isOk();
  }

  private WebTestClient.ResponseSpec preflight(String origin) {
    return client
        .options()
        .uri("/api/v1/courses")
        .header("Origin", origin)
        .header("Access-Control-Request-Method", "GET")
        .exchange();
  }

  private WebTestClient.ResponseSpec get(String path, String token, String correlationId) {
    return client
        .mutate()
        .responseTimeout(Duration.ofSeconds(10))
        .build()
        .get()
        .uri(path)
        .headers(headers -> headers.setBearerAuth(token))
        .header("X-Correlation-Id", correlationId)
        .exchange();
  }

  private static String newUser() {
    return UUID.randomUUID().toString();
  }

  private static HttpServer startCourseService() {
    try {
      HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
      server.createContext(
          "/api/v1/",
          exchange -> {
            RECEIVED_CORRELATION_ID.set(exchange.getRequestHeaders().getFirst("X-Correlation-Id"));
            byte[] body = "course".getBytes();
            exchange.getResponseHeaders().set("X-Correlation-Id", "from-service");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
          });
      // Never answers, so the gateway has to give up by itself.
      server.createContext("/api/v1/courses/slow", exchange -> {});
      server.start();
      return server;
    } catch (IOException ex) {
      throw new IllegalStateException(ex);
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class RedisConfig {

    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
      return new GenericContainer<>("redis:8-alpine").withExposedPorts(6379);
    }
  }
}
