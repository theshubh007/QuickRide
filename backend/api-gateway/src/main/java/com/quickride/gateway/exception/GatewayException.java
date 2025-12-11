package com.quickride.gateway.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class GatewayException extends RuntimeException {
    private final String errorCode;
    private final HttpStatus httpStatus;

    public GatewayException(String errorCode, String message, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public static GatewayException unauthorized(String message) {
        return new GatewayException("UNAUTHORIZED", message, HttpStatus.UNAUTHORIZED);
    }

    public static GatewayException forbidden(String message) {
        return new GatewayException("FORBIDDEN", message, HttpStatus.FORBIDDEN);
    }

    public static GatewayException badRequest(String message) {
        return new GatewayException("BAD_REQUEST", message, HttpStatus.BAD_REQUEST);
    }

    public static GatewayException tooManyRequests(String message) {
        return new GatewayException("TOO_MANY_REQUESTS", message, HttpStatus.TOO_MANY_REQUESTS);
    }

    public static GatewayException serviceUnavailable(String message) {
        return new GatewayException("SERVICE_UNAVAILABLE", message, HttpStatus.SERVICE_UNAVAILABLE);
    }

    public static GatewayException internalError(String message) {
        return new GatewayException("INTERNAL_ERROR", message, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
