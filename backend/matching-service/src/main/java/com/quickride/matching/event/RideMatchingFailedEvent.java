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
public class RideMatchingFailedEvent {
    private String rideId;
    private String reason;
    private LocalDateTime timestamp;

    public RideMatchingFailedEvent(String rideId, String reason, LocalDateTime timestamp) {
        this.rideId = rideId;
        this.reason = reason;
        this.timestamp = timestamp;
    }
}
