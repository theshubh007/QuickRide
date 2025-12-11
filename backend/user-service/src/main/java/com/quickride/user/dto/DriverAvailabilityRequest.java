package com.quickride.user.dto;

import com.quickride.user.model.DriverStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverAvailabilityRequest {
    
    @NotNull(message = "Status is required")
    private DriverStatus status;

    private Double latitude;
    private Double longitude;
}
