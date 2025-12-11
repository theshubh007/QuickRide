package com.quickride.mapbox.controller;

import com.quickride.mapbox.model.LocationUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

/**
 * WebSocket controller for real-time location updates
 * Requirements: 5.2
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class LocationWebSocketController {
    
    private final SimpMessagingTemplate messagingTemplate;
    
    /**
     * Receive location update from driver and broadcast to subscribers
     */
    @MessageMapping("/location/update")
    public void handleLocationUpdate(@Payload LocationUpdate locationUpdate) {
        log.debug("Received location update for driver: {} on ride: {}",
                locationUpdate.getDriverId(), locationUpdate.getRideId());
        
        // Broadcast to all subscribers of this ride
        String destination = "/topic/ride/" + locationUpdate.getRideId() + "/location";
        messagingTemplate.convertAndSend(destination, locationUpdate);
        
        log.debug("Broadcasted location update to: {}", destination);
    }
    
    /**
     * Send location update to specific ride subscribers
     * Called by Kafka consumer
     */
    public void sendLocationUpdate(String rideId, LocationUpdate locationUpdate) {
        String destination = "/topic/ride/" + rideId + "/location";
        messagingTemplate.convertAndSend(destination, locationUpdate);
        log.debug("Sent location update to ride: {}", rideId);
    }
}
