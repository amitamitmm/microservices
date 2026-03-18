package com.aptota.orderservice.config;

import feign.RequestInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class FeignClientConfig {

    public static final String CORRELATION_ID_HEADER
            = "X-Correlation-ID";
    public static final String CORRELATION_ID_MDC_KEY
            = "correlationId";

    @Bean
    public RequestInterceptor correlationIdInterceptor() {
        return requestTemplate -> {
            // ✅ Get correlationId from MDC
            String correlationId = MDC.get(CORRELATION_ID_MDC_KEY);

            if (correlationId != null && !correlationId.isBlank()) {
                // ✅ Add to all outgoing Feign requests
                requestTemplate.header(
                        CORRELATION_ID_HEADER, correlationId);

                log.debug("Feign request | correlationId: {} | "
                        + "url: {}",
                        correlationId,
                        requestTemplate.url());
            }
        };
    }
}