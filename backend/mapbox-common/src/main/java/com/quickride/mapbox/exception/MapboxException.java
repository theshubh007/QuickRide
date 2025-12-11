package com.quickride.mapbox.exception;

public class MapboxException extends RuntimeException {
    
    public MapboxException(String message) {
        super(message);
    }
    
    public MapboxException(String message, Throwable cause) {
        super(message, cause);
    }
}
