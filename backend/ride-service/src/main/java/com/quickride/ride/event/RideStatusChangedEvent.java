package com.quickride.ride.event;

import com.quickride.ride.model.RideStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RideStatusChangedEvent {
    private String rideId;
    private String riderId;
    private String driverId;
    private RideStatus oldStatus;
    private RideStatus newStatus;
    private LocalDateTime timestamp;
}
