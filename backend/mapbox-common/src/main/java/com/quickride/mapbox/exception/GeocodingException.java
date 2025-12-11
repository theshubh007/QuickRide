package com.quickride.mapbox.exception;

public class GeocodingException extends MapboxException {
    
    public GeocodingException(String message) {
        super(message);
    }
    
    public GeocodingException(String message, Throwable cause) {
        super(message, cause);
    }
}
