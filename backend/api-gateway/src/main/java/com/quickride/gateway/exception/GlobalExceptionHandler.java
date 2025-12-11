package com.quickride.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickride.gateway.dto.ErrorResponse;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Slf4j
@Component
@Order(-2)
@RequiredArgsConstructor
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        String correlationId = exchange.getRequest().getHeaders().getFirst("X-Correlation-Id");
        String path = exchange.getRequest().getURI().getPath();

        ErrorResponse errorResponse;
        HttpStatus status;

        if (ex instanceof GatewayException) {
            GatewayException gatewayEx = (GatewayException) ex;
            status = gatewayEx.getHttpStatus();
            errorResponse = buildErrorResponse(
                    gatewayEx.getErrorCode(),
                    gatewayEx.getMessage(),
                    path,
                    correlationId
            );
            log.warn("Gateway exception: {} - {}", gatewayEx.getErrorCode(), gatewayEx.getMessage());

        } else if (ex instanceof ExpiredJwtException) {
            status = HttpStatus.UNAUTHORIZED;
            errorResponse = buildErrorResponse(
                    "TOKEN_EXPIRED",
                    "JWT token has expired",
                    path,
                    correlationId
            );
            log.warn("Expired JWT token");

        } else if (ex instanceof JwtException) {
            status = HttpStatus.UNAUTHORIZED;
            errorResponse = buildErrorResponse(
                    "INVALID_TOKEN",
                    "Invalid JWT token",
                    path,
                    correlationId
            );
            log.warn("Invalid JWT token: {}", ex.getMessage());

        } else if (ex instanceof ResponseStatusException) {
            ResponseStatusException responseEx = (ResponseStatusException) ex;
            status = HttpStatus.valueOf(responseEx.getStatusCode().value());
            errorResponse = buildErrorResponse(
                    "GATEWAY_ERROR",
                    responseEx.getReason() != null ? responseEx.getReason() : "Gateway error",
                    path,
                    correlationId
            );
            log.error("Response status exception: {}", responseEx.getMessage());

        } else {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            errorResponse = buildErrorResponse(
                    "INTERNAL_ERROR",
                    "An unexpected error occurred",
                    path,
                    correlationId
            );
            log.error("Unexpected error: ", ex);
        }

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(errorResponse);
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            log.error("Error serializing error response", e);
            return exchange.getResponse().setComplete();
        }
    }

    private ErrorResponse buildErrorResponse(String code, String message, String path, String correlationId) {
        return ErrorResponse.builder()
                .error(ErrorResponse.ErrorDetail.builder()
                        .code(code)
                        .message(message)
                        .timestamp(LocalDateTime.now())
                        .path(path)
                        .correlationId(correlationId)
                        .build())
                .build();
    }
}
