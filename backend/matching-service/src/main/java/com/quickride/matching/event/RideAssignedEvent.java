package com.quickride.matching.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RideAssignedEvent {
    private String rideId;
    private String riderId;
    private String driverId;
    private String driverName;
    private Double driverLatitude;
    private Double driverLongitude;
    private Double driverDistance;
    private Double pickupLatitude;
    private Double pickupLongitude;
    private String pickupAddress;
    private Double dropoffLatitude;
    private Double dropoffLongitude;
    private String dropoffAddress;
    private Double estimatedFare;
    private LocalDateTime timestamp;
}
