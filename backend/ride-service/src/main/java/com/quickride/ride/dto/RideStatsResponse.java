package com.quickride.ride.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RideStatsResponse {
    private Long totalRides;
    private Long completedRides;
    private Long cancelledRides;
    private Double totalEarnings;
    private Double averageRating;
    private Double totalDistance;
}
