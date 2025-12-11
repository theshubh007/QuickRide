package com.quickride.matching.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AcceptRideResponse {
    private String rideId;
    private String driverId;
    private String status;
    private String message;
}
