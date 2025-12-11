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
public class RideReassignmentNeededEvent {
    private String rideId;
    private Integer attemptNumber;
    private LocalDateTime timestamp;

    public RideReassignmentNeededEvent(String rideId, Integer attemptNumber, LocalDateTime timestamp) {
        this.rideId = rideId;
        this.attemptNumber = attemptNumber;
        this.timestamp = timestamp;
    }
}
