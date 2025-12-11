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
public class RideAcceptedEvent {
    private String rideId;
    private String driverId;
    private LocalDateTime timestamp;

    public RideAcceptedEvent(String rideId, String driverId, LocalDateTime timestamp) {
        this.rideId = rideId;
        this.driverId = driverId;
        this.timestamp = timestamp;
    }
}
