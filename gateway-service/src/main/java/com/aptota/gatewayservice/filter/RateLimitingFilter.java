package com.aptota.gatewayservice.filter;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;

@Component
@Slf4j
public class RateLimitingFilter implements GlobalFilter, Ordered {

    private final RateLimiterRegistry rateLimiterRegistry;

    // Different rate limits per service
    private static final Map<String, RateLimiterConfig> SERVICE_CONFIGS = Map.of(
            "product-service", RateLimiterConfig.custom()
                    .limitForPeriod(50)
                    .limitRefreshPeriod(Duration.ofSeconds(1))
                    .timeoutDuration(Duration.ZERO)
                    .build(),
            "order-service", RateLimiterConfig.custom()
                    .limitForPeriod(30)
                    .limitRefreshPeriod(Duration.ofSeconds(1))
                    .timeoutDuration(Duration.ZERO)
                    .build(),
            "user-service", RateLimiterConfig.custom()
                    .limitForPeriod(20)
                    .limitRefreshPeriod(Duration.ofSeconds(1))
                    .timeoutDuration(Duration.ZERO)
                    .build(),
            "global", RateLimiterConfig.custom()
                    .limitForPeriod(100)
                    .limitRefreshPeriod(Duration.ofSeconds(1))
                    .timeoutDuration(Duration.ZERO)
                    .build()
    );

    public RateLimitingFilter() {
        this.rateLimiterRegistry = RateLimiterRegistry.ofDefaults();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange,
                             GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        String clientIp = exchange.getRequest()
                .getRemoteAddress()
                .getAddress()
                .getHostAddress();

        String serviceName = resolveServiceName(path);
        RateLimiterConfig config = SERVICE_CONFIGS.getOrDefault(
                serviceName, SERVICE_CONFIGS.get("global"));

        // Rate limiter key = service + IP (per service per client)
        String key = serviceName + ":" + clientIp;
        RateLimiter rateLimiter = rateLimiterRegistry
                .rateLimiter(key, config);

        boolean permitted = rateLimiter.acquirePermission();

        if (!permitted) {
            log.warn("Rate limit exceeded | Service: {} | IP: {} | Path: {}",
                    serviceName, clientIp, path);
            return onRateLimitExceeded(exchange, serviceName,
                    config.getLimitForPeriod());
        }

        log.debug("Request permitted | Service: {} | IP: {} | Available: {}",
                serviceName, clientIp,
                rateLimiter.getMetrics().getAvailablePermissions());

        return chain.filter(exchange);
    }

    private String resolveServiceName(String path) {
        if (path.startsWith("/api/v1/products")) return "product-service";
        if (path.startsWith("/api/v1/orders"))   return "order-service";
        if (path.startsWith("/api/v1/users"))    return "user-service";
        if (path.startsWith("/api/v1/auth"))     return "user-service";
        return "global";
    }

    private Mono<Void> onRateLimitExceeded(ServerWebExchange exchange,
                                           String serviceName,
                                           int limit) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().add("Content-Type", "application/json");
        response.getHeaders().add("X-RateLimit-Limit",
                String.valueOf(limit));
        response.getHeaders().add("X-RateLimit-Retry-After", "1");

        String body = """
                {
                    "status": 429,
                    "error": "Too Many Requests",
                    "message": "Rate limit exceeded for %s. Max %d requests/second.",
                    "retryAfter": "1 second"
                }
                """.formatted(serviceName, limit);

        var buffer = response.bufferFactory().wrap(body.getBytes());
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        // Run after LoggingFilter, before AuthenticationFilter
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}