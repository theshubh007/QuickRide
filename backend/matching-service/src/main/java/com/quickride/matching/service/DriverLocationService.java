package com.quickride.matching.service;

import com.quickride.matching.dto.DriverLocationRequest;
import com.quickride.matching.dto.DriverLocationResponse;
import com.quickride.matching.event.DriverLocationUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriverLocationService {

    private final StringRedisTemplate redisTemplate;
    private final KafkaProducerService kafkaProducerService;

    private static final String DRIVER_LOCATION_KEY = "driver:locations";
    private static final String DRIVER_STATUS_KEY_PREFIX = "driver:status:";
    private static final String LOCATION_UPDATED_TOPIC = "driver.location.updated";
    private static final long LOCATION_TTL_HOURS = 24;

    public DriverLocationResponse updateDriverLocation(String driverId, DriverLocationRequest request) {
        log.info("Updating location for driverId: {} to ({}, {})", 
                driverId, request.getLatitude(), request.getLongitude());

        // Validate coordinates
        validateCoordinates(request.getLatitude(), request.getLongitude());

        // Store location in Redis using GEOADD
        Point point = new Point(request.getLongitude(), request.getLatitude());
        redisTemplate.opsForGeo().add(
                DRIVER_LOCATION_KEY,
                point,
                driverId
        );

        // Store driver status separately
        if (request.getStatus() != null) {
            String statusKey = DRIVER_STATUS_KEY_PREFIX + driverId;
            redisTemplate.opsForValue().set(statusKey, request.getStatus(), LOCATION_TTL_HOURS, TimeUnit.HOURS);
        }

        log.debug("Driver location stored in Redis for driverId: {}", driverId);

        // Publish location update event to Kafka
        publishLocationUpdateEvent(driverId, request);

        return DriverLocationResponse.builder()
                .driverId(driverId)
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .status(request.getStatus())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private void validateCoordinates(Double latitude, Double longitude) {
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Invalid latitude: must be between -90 and 90");
        }
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Invalid longitude: must be between -180 and 180");
        }
    }

    private void publishLocationUpdateEvent(String driverId, DriverLocationRequest request) {
        DriverLocationUpdatedEvent event = DriverLocationUpdatedEvent.builder()
                .driverId(driverId)
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .status(request.getStatus())
                .timestamp(LocalDateTime.now())
                .build();

        kafkaProducerService.sendEvent(LOCATION_UPDATED_TOPIC, driverId, event);
    }
}
