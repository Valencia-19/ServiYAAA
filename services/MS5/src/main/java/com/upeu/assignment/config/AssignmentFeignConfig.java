package com.upeu.assignment.config;

import feign.RequestInterceptor;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

@Configuration
public class AssignmentFeignConfig {

    @Bean
    public RequestInterceptor correlationIdRequestInterceptor() {
        return template -> {
            String correlationId = MDC.get("correlationId");
            if (correlationId == null || correlationId.isBlank()) {
                correlationId = UUID.randomUUID().toString();
            }
            template.header("X-Correlation-Id", correlationId);
        };
    }

    @Bean
    public RequestInterceptor internalTokenRequestInterceptor(
            @Value("${serviya.internal-token:${INTERNAL_SERVICE_TOKEN:}}") String internalToken
    ) {
        return template -> {
            if (internalToken != null && !internalToken.isBlank()) {
                template.header("X-Internal-Token", internalToken);
            }
        };
    }
}
