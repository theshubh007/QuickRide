package com.quickride.mapbox.exception;

public class RouteCalculationException extends MapboxException {
    
    public RouteCalculationException(String message) {
        super(message);
    }
    
    public RouteCalculationException(String message, Throwable cause) {
        super(message, cause);
    }
}
