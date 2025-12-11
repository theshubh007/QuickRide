package com.quickride.ride.dto;

import com.quickride.ride.model.RideStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRideStatusRequest {
    
    @NotNull(message = "Status is required")
    private RideStatus status;

    private String driverId;
    private Double actualFare;
    private Double distance;
    private Integer duration;
}
