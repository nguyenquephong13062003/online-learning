package com.learning.user.common.config;

import com.learning.user.common.exception.BusinessException;
import com.learning.user.common.exception.CommonErrorCode;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.time.Duration;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

/**
 * Protects calls to other systems with a circuit breaker and, when they may be repeated, retries.
 *
 * <p>A 4xx answer is a valid reply, so it reaches the caller unchanged and is neither retried nor
 * counted as a failure.
 */
@Slf4j
@Component
public class RemoteCaller {

  private static final int MAX_ATTEMPTS = 3;
  private static final Duration FIRST_WAIT = Duration.ofMillis(100);
  private static final double BACKOFF_MULTIPLIER = 2.0;
  private static final double JITTER = 0.5;

  private final Resilience4JCircuitBreakerFactory circuitBreakers;
  private final Retry retry =
      Retry.of(
          "remote-call",
          RetryConfig.custom()
              .maxAttempts(MAX_ATTEMPTS)
              .intervalFunction(
                  IntervalFunction.ofExponentialRandomBackoff(
                      FIRST_WAIT, BACKOFF_MULTIPLIER, JITTER))
              .ignoreExceptions(HttpClientErrorException.class, CallNotPermittedException.class)
              .build());

  public RemoteCaller(Resilience4JCircuitBreakerFactory circuitBreakers) {
    this.circuitBreakers = circuitBreakers;
    circuitBreakers.configureDefault(id ->
        new Resilience4JConfigBuilder(id)
            .circuitBreakerConfig(
                CircuitBreakerConfig.custom()
                    .slidingWindowSize(20)
                    .minimumNumberOfCalls(10)
                    .failureRateThreshold(50)
                    .waitDurationInOpenState(Duration.ofSeconds(10))
                    .ignoreExceptions(HttpClientErrorException.class)
                    .build())
            .build());
  }

  /** For idempotent calls only, because a failed call is made again. */
  public <T> T call(String service, Supplier<T> request) {
    return translateFailure(service, Retry.decorateSupplier(retry, protect(service, request)));
  }

  /** For calls that must not be repeated, such as creating a record. */
  public <T> T callOnce(String service, Supplier<T> request) {
    return translateFailure(service, protect(service, request));
  }

  private <T> Supplier<T> protect(String service, Supplier<T> request) {
    CircuitBreaker circuitBreaker = circuitBreakers.create(service);
    return () -> circuitBreaker.run(request, RemoteCaller::rethrow);
  }

  private static <T> T translateFailure(String service, Supplier<T> call) {
    try {
      return call.get();
    } catch (HttpClientErrorException ex) {
      throw ex;
    } catch (RuntimeException ex) {
      log.warn("Call to {} failed: {}", service, ex.toString());
      throw new BusinessException(CommonErrorCode.DEPENDENCY_UNAVAILABLE);
    }
  }

  private static <T> T rethrow(Throwable failure) {
    if (failure instanceof RuntimeException exception) {
      throw exception;
    }
    throw new IllegalStateException(failure);
  }
}
