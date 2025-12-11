package com.quickride.user.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateDriverProfileRequest {
    
    @Size(min = 5, max = 50, message = "License number must be between 5 and 50 characters")
    private String licenseNumber;

    @Size(min = 2, max = 50, message = "Vehicle type must be between 2 and 50 characters")
    private String vehicleType;

    @Size(min = 2, max = 100, message = "Vehicle model must be between 2 and 100 characters")
    private String vehicleModel;

    @Size(min = 2, max = 20, message = "Vehicle plate must be between 2 and 20 characters")
    private String vehiclePlate;
}
