package com.quickride.mapbox.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickride.mapbox.model.LocationUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Service for managing real-time location tracking
 * Requirements: 5.2
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LocationTrackingService {
    
    private static final String LOCATION_UPDATES_TOPIC = "location-updates";
    
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    
    /**
     * Publish location update to Kafka
     * This will be consumed and pushed to WebSocket subscribers
     */
    public void publishLocationUpdate(LocationUpdate locationUpdate) {
        try {
            String message = objectMapper.writeValueAsString(locationUpdate);
            
            kafkaTemplate.send(LOCATION_UPDATES_TOPIC, locationUpdate.getDriverId(), message)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish location update for driver: {}",
                                    locationUpdate.getDriverId(), ex);
                        } else {
                            log.debug("Published location update for driver: {} on ride: {}",
                                    locationUpdate.getDriverId(), locationUpdate.getRideId());
                        }
                    });
            
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize location update", e);
        }
    }
}
