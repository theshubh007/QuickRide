package com.quickride.matching.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverLocationResponse {
    private String driverId;
    private Double latitude;
    private Double longitude;
    private String status;
    private LocalDateTime updatedAt;
}
