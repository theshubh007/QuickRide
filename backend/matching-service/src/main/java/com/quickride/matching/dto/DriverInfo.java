package com.quickride.matching.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverInfo {
    private String driverId;
    private Double latitude;
    private Double longitude;
    private Double distance;
    private Double rating;
    private Double acceptanceRate;
    private Double score;
    private String vehicleType;
    private String status;
}
