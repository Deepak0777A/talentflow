package com.talentflow.job_service.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Supplier;

@Component
public class GeminiRequests {
    private final MeterRegistry metrics;
    private final RateLimiter budget = limiter("gemini-total", 30);
    private final Cache<String, RateLimiter> users = Caffeine.newBuilder()
            .maximumSize(10_000).expireAfterAccess(Duration.ofMinutes(5)).build();
    private final CircuitBreaker circuit = CircuitBreaker.of("gemini", CircuitBreakerConfig.custom()
            .slidingWindowSize(10).minimumNumberOfCalls(5).failureRateThreshold(50)
            .waitDurationInOpenState(Duration.ofSeconds(30)).build());

    public GeminiRequests(MeterRegistry metrics) {
        this.metrics = metrics;
    }

    public <T> T call(String principal, String operation, Supplier<T> request) {
        if (!users.get(principal, ignored -> limiter("gemini-user", 5)).acquirePermission()
                || !budget.acquirePermission()) {
            metrics.counter("talentflow.ai.rejected", "operation", operation).increment();
            throw new Failure(HttpStatus.TOO_MANY_REQUESTS, "AI request limit reached. Try again in a minute.");
        }
        Timer.Sample timer = Timer.start(metrics);
        String outcome = "success";
        try {
            return circuit.executeSupplier(request);
        } catch (CallNotPermittedException ex) {
            outcome = "circuit_open";
            throw unavailable();
        } catch (RuntimeException ex) {
            outcome = "failure";
            throw unavailable();
        } finally {
            timer.stop(metrics.timer("talentflow.ai.request", "operation", operation, "outcome", outcome));
        }
    }

    public static Failure unavailable() {
        return new Failure(HttpStatus.SERVICE_UNAVAILABLE, "AI generation is unavailable. Try again later.");
    }

    private static RateLimiter limiter(String name, int limit) {
        return RateLimiter.of(name, RateLimiterConfig.custom().limitForPeriod(limit)
                .limitRefreshPeriod(Duration.ofMinutes(1)).timeoutDuration(Duration.ZERO).build());
    }

    public static final class Failure extends RuntimeException {
        private final HttpStatus status;

        public Failure(HttpStatus status, String message) {
            super(message);
            this.status = status;
        }

        public HttpStatus status() {
            return status;
        }
    }
}
