package com.quickride.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Slf4j
@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
    private static final String START_TIME_ATTR = "startTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // Generate or extract correlation ID
        String correlationId = request.getHeaders().getFirst(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }

        // Make correlation ID effectively final for lambda
        final String finalCorrelationId = correlationId;

        // Add correlation ID to request and response headers
        ServerHttpRequest modifiedRequest = request.mutate()
                .header(CORRELATION_ID_HEADER, finalCorrelationId)
                .build();

        ServerWebExchange modifiedExchange = exchange.mutate()
                .request(modifiedRequest)
                .build();

        // Add correlation ID to response
        ServerHttpResponse response = modifiedExchange.getResponse();
        response.getHeaders().add(CORRELATION_ID_HEADER, finalCorrelationId);

        // Record start time
        long startTime = System.currentTimeMillis();
        modifiedExchange.getAttributes().put(START_TIME_ATTR, startTime);

        // Log request
        log.info("Request: {} {} | Correlation-Id: {} | IP: {}",
                request.getMethod(),
                request.getURI(),
                finalCorrelationId,
                getClientIp(request));

        return chain.filter(modifiedExchange)
                .then(Mono.fromRunnable(() -> {
                    // Log response
                    long duration = System.currentTimeMillis() - startTime;
                    log.info("Response: {} {} | Status: {} | Duration: {}ms | Correlation-Id: {}",
                            request.getMethod(),
                            request.getURI(),
                            response.getStatusCode(),
                            duration,
                            finalCorrelationId);
                }));
    }

    private String getClientIp(ServerHttpRequest request) {
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        if (request.getRemoteAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }
        
        return "unknown";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
