package com.quickride.mapbox.controller;

import com.quickride.mapbox.model.LocationUpdate;
import com.quickride.mapbox.service.LocationTrackingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * REST controller for location updates
 * Provides HTTP endpoint for drivers to send location updates
 * Requirements: 5.2
 */
@RestController
@RequestMapping("/api/v1/location")
@RequiredArgsConstructor
@Slf4j
public class LocationController {
    
    private final LocationTrackingService locationTrackingService;
    
    /**
     * Receive location update from driver
     * This will be published to Kafka and pushed to WebSocket subscribers
     */
    @PostMapping("/update")
    public ResponseEntity<Void> updateLocation(@Valid @RequestBody LocationUpdate locationUpdate) {
        log.debug("Received location update via HTTP for driver: {} on ride: {}",
                locationUpdate.getDriverId(), locationUpdate.getRideId());
        
        locationTrackingService.publishLocationUpdate(locationUpdate);
        
        return ResponseEntity.ok().build();
    }
}
