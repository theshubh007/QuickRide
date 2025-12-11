package com.quickride.user.dto;

import com.quickride.user.model.DriverStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverProfileResponse {
    private String userId;
    private String name;
    private String email;
    private String phone;
    private String photoUrl;
    private Double rating;
    private Integer totalRides;
    private String licenseNumber;
    private String vehicleType;
    private String vehicleModel;
    private String vehiclePlate;
    private DriverStatus status;
    private Double currentLatitude;
    private Double currentLongitude;
    private LocalDateTime createdAt;
}
