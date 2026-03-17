package com.aptota.gatewayservice.filter;

import com.aptota.gatewayservice.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
@Slf4j
public class AuthenticationFilter extends
        AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    private static final List<String> PUBLIC_ENDPOINTS = List.of(
            "/user-service/api/v1/users/login",
            "/user-service/api/v1/users/register",
            "/user-service/api/v1/users/refresh",
            "/actuator",
            "/fallback"
    );

    @Autowired
    private JwtUtil jwtUtil;

    public AuthenticationFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String path = request.getURI().getPath();

            log.info("Incoming request: {} {}", request.getMethod(), path);

            // Skip authentication for public endpoints
            if (isPublicEndpoint(path)) {
                log.info("Public endpoint - skipping auth: {}", path);
                return chain.filter(exchange);
            }

            // Get Authorization header
            String authHeader = request.getHeaders()
                    .getFirst(HttpHeaders.AUTHORIZATION);

            // Check missing header
            if (authHeader == null || authHeader.isBlank()) {
                log.error("Missing Authorization header for path: {}", path);
                return onError(exchange,
                        "Missing Authorization header",
                        HttpStatus.UNAUTHORIZED);
            }

            // Check Bearer format
            if (!authHeader.startsWith("Bearer ")) {
                log.error("Invalid Authorization header format for path: {}", path);
                return onError(exchange,
                        "Invalid Authorization header format",
                        HttpStatus.UNAUTHORIZED);
            }

            // Extract and validate token
            String token = authHeader.substring(7);

            if (!jwtUtil.validateToken(token)) {
                log.error("Invalid or expired JWT token for path: {}", path);
                return onError(exchange,
                        "Invalid or expired token",
                        HttpStatus.UNAUTHORIZED);
            }

            // Extract user info and forward to downstream services
            String username = jwtUtil.extractUsername(token);
            String role = jwtUtil.extractRole(token);

            log.info("Authenticated user: {} | Role: {} | Path: {}",
                    username, role, path);

            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("X-Auth-User", username)
                    .header("X-Auth-Role", role)
                    .build();

            return chain.filter(
                    exchange.mutate().request(mutatedRequest).build());
        };
    }

    private boolean isPublicEndpoint(String path) {
        return PUBLIC_ENDPOINTS.stream().anyMatch(path::startsWith);
    }

    private Mono<Void> onError(ServerWebExchange exchange,
                               String message,
                               HttpStatus status) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().add("Content-Type", "application/json");

        String body = """
                {
                    "status": %d,
                    "error": "%s",
                    "message": "%s"
                }
                """.formatted(status.value(), status.getReasonPhrase(), message);

        var buffer = response.bufferFactory().wrap(body.getBytes());
        return response.writeWith(Mono.just(buffer));
    }

    public static class Config {
        // Config placeholder for filter factory
    }
}