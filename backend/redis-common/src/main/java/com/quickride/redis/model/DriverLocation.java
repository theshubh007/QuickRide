package com.quickride.redis.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Represents a driver's location for geospatial caching in Redis.
 * Used for real-time driver tracking and proximity-based matching.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverLocation implements Serializable {
    
    private String driverId;
    private Double latitude;
    private Double longitude;
    private String status; // AVAILABLE, BUSY, OFFLINE
    private String vehicleType; // SEDAN, SUV, LUXURY
    private Double rating;
    private Double acceptanceRate;
    private LocalDateTime lastUpdated;
}
