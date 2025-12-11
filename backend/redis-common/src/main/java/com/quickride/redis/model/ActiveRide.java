package com.quickride.redis.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Represents an active ride cached in Redis for fast access.
 * Used for real-time ride tracking and status updates.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActiveRide implements Serializable {
    
    private String rideId;
    private String riderId;
    private String driverId;
    private String status; // REQUESTED, ASSIGNED, ACCEPTED, STARTED, COMPLETED, CANCELLED
    private Double pickupLat;
    private Double pickupLng;
    private String pickupAddress;
    private Double dropoffLat;
    private Double dropoffLng;
    private String dropoffAddress;
    private Double estimatedFare;
    private Double distance;
    private Integer estimatedDuration;
    private LocalDateTime createdAt;
    private LocalDateTime startedAt;
}
