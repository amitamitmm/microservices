package com.aptota.gatewayservice.config;

import com.aptota.gatewayservice.filter.AuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class GatewayConfig {

    @Autowired
    private AuthenticationFilter authenticationFilter;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()

                //Public endpoints
                .route("user-login", r -> r
                        .path("/user-service/api/v1/users/login")
                        .filters(f -> f
                                .addRequestHeader(
                                        "X-Gateway-Source", "gateway-service"))
                        .uri("lb://user-service")
                )

                .route("user-register", r -> r
                        .path("/user-service/api/v1/users/register")
                        .filters(f -> f
                                .addRequestHeader(
                                        "X-Gateway-Source", "gateway-service"))
                        .uri("lb://user-service")
                )

                .route("user-refresh-token", r -> r
                        .path("/user-service/api/v1/users/refresh")
                        .filters(f -> f
                                .addRequestHeader(
                                        "X-Gateway-Source", "gateway-service"))
                        .uri("lb://user-service")
                )
                //Protected endpoints
                //User-Service
                .route("user-service", r -> r
                        .path("/user-service/api/v1/users/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(
                                        new AuthenticationFilter.Config()))
                                .circuitBreaker(config -> config
                                        .setName("user-service")
                                        .setFallbackUri(
                                                "forward:/fallback/user"))
                                .addRequestHeader(
                                        "X-Gateway-Source", "gateway-service"))
                        .uri("lb://user-service")
                )
                // ── Product Service ───────────────────────────────────
                .route("product-service", r -> r
                        .path("/product-service/api/v1/products/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(
                                        new AuthenticationFilter.Config()))
                                .circuitBreaker(config -> config
                                        .setName("product-service")
                                        .setFallbackUri(
                                                "forward:/fallback/product"))
                                .retry(retry -> retry
                                        .setRetries(3)
                                        .setBackoff(
                                                Duration.ofMillis(100),
                                                Duration.ofMillis(1000),
                                                2, true))
                                .addRequestHeader(
                                        "X-Gateway-Source", "gateway-service")
                                .addResponseHeader(
                                        "X-Gateway-Response", "product-service")
                        )
                        .uri("lb://product-service")
                )

                // ── Order Service ─────────────────────────────────────
                .route("order-service", r -> r
                        .path("/order-service/api/v1/orders/**")
                        .filters(f -> f
                                .filter(authenticationFilter.apply(
                                        new AuthenticationFilter.Config()))
                                .circuitBreaker(config -> config
                                        .setName("order-service")
                                        .setFallbackUri(
                                                "forward:/fallback/order"))
                                .retry(retry -> retry
                                        .setRetries(3)
                                        .setBackoff(
                                                Duration.ofMillis(100),
                                                Duration.ofMillis(1000),
                                                2, true))
                                .addRequestHeader(
                                        "X-Gateway-Source", "gateway-service")
                        )
                        .uri("lb://order-service")
                )

                .build();
    }
}