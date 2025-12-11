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
public class DriverLocationUpdatedEvent {
    private String driverId;
    private Double latitude;
    private Double longitude;
    private String status;
    private LocalDateTime timestamp;
}
