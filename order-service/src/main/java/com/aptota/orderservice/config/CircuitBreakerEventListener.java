package com.aptota.orderservice.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CircuitBreakerEventListener {

    private final CircuitBreakerRegistry circuitBreakerRegistry;

    @PostConstruct
    public void registerEventListeners() {

        // ── Product Service Circuit Breaker ───────────────
        CircuitBreaker productCB = circuitBreakerRegistry
                .circuitBreaker("product-service");

        productCB.getEventPublisher()

            .onStateTransition(event -> log.warn(
                    "Circuit Breaker | product-service | "
                    + "State changed: {} → {}",
                    event.getStateTransition().getFromState(),
                    event.getStateTransition().getToState()))

            .onCallNotPermitted(event -> log.warn(
                    "Circuit Breaker | product-service | "
                    + "Call BLOCKED - circuit is OPEN"))

            .onSuccess(event -> log.debug(
                    "Circuit Breaker | product-service | "
                    + "Call SUCCESS | duration: {}ms",
                    event.getElapsedDuration().toMillis()))

            .onError(event -> log.error(
                    "Circuit Breaker | product-service | "
                    + "Call FAILED | duration: {}ms | error: {}",
                    event.getElapsedDuration().toMillis(),
                    event.getThrowable().getMessage()));

        // ── User Service Circuit Breaker ──────────────────
        CircuitBreaker userCB = circuitBreakerRegistry
                .circuitBreaker("user-service");

        userCB.getEventPublisher()

            .onStateTransition(event -> log.warn(
                    "Circuit Breaker | user-service | "
                    + "State changed: {} → {}",
                    event.getStateTransition().getFromState(),
                    event.getStateTransition().getToState()))

            .onCallNotPermitted(event -> log.warn(
                    "Circuit Breaker | user-service | "
                    + "Call BLOCKED - circuit is OPEN"));
    }
}