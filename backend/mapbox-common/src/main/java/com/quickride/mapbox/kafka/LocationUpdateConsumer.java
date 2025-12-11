package com.quickride.mapbox.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickride.mapbox.controller.LocationWebSocketController;
import com.quickride.mapbox.model.LocationUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer for location update events
 * Consumes location updates and pushes them to WebSocket subscribers
 * Requirements: 5.2
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LocationUpdateConsumer {
    
    private final LocationWebSocketController webSocketController;
    private final ObjectMapper objectMapper;
    
    /**
     * Consume location update events from Kafka and push to WebSocket
     * Updates are pushed every 5 seconds as per requirements
     */
    @KafkaListener(
            topics = "location-updates",
            groupId = "location-websocket-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeLocationUpdate(String message) {
        try {
            LocationUpdate locationUpdate = objectMapper.readValue(message, LocationUpdate.class);
            
            log.debug("Consumed location update from Kafka for driver: {} on ride: {}",
                    locationUpdate.getDriverId(), locationUpdate.getRideId());
            
            // Push to WebSocket subscribers
            if (locationUpdate.getRideId() != null) {
                webSocketController.sendLocationUpdate(locationUpdate.getRideId(), locationUpdate);
            }
            
        } catch (Exception e) {
            log.error("Failed to process location update message: {}", message, e);
        }
    }
}
