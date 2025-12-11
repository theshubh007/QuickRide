package com.quickride.user.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickride.user.dto.DriverAvailabilityRequest;
import com.quickride.user.dto.DriverProfileResponse;
import com.quickride.user.dto.UpdateDriverProfileRequest;
import com.quickride.user.exception.ResourceNotFoundException;
import com.quickride.user.model.DriverProfile;
import com.quickride.user.model.DriverStatus;
import com.quickride.user.model.User;
import com.quickride.user.model.UserRole;
import com.quickride.user.repository.DriverProfileRepository;
import com.quickride.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriverService {

    private final UserRepository userRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String DRIVER_STATUS_KEY_PREFIX = "driver:status:";
    private static final long DRIVER_STATUS_TTL = 24; // hours

    public DriverProfileResponse getDriverProfile(String driverId) {
        log.debug("Fetching driver profile for driverId: {}", driverId);
        
        User user = userRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found with id: " + driverId));

        if (user.getRole() != UserRole.DRIVER) {
            throw new ResourceNotFoundException("User is not a driver");
        }

        DriverProfile driverProfile = driverProfileRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver profile not found for id: " + driverId));

        return mapToDriverProfileResponse(user, driverProfile);
    }

    @Transactional
    public DriverProfileResponse updateDriverProfile(String driverId, UpdateDriverProfileRequest request) {
        log.debug("Updating driver profile for driverId: {}", driverId);
        
        User user = userRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found with id: " + driverId));

        if (user.getRole() != UserRole.DRIVER) {
            throw new ResourceNotFoundException("User is not a driver");
        }

        DriverProfile driverProfile = driverProfileRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver profile not found for id: " + driverId));

        if (request.getLicenseNumber() != null) {
            driverProfile.setLicenseNumber(request.getLicenseNumber());
        }
        if (request.getVehicleType() != null) {
            driverProfile.setVehicleType(request.getVehicleType());
        }
        if (request.getVehicleModel() != null) {
            driverProfile.setVehicleModel(request.getVehicleModel());
        }
        if (request.getVehiclePlate() != null) {
            driverProfile.setVehiclePlate(request.getVehiclePlate());
        }

        DriverProfile updatedProfile = driverProfileRepository.save(driverProfile);
        log.info("Driver profile updated successfully for driverId: {}", driverId);

        return mapToDriverProfileResponse(user, updatedProfile);
    }

    @Transactional
    public DriverProfileResponse updateDriverAvailability(String driverId, DriverAvailabilityRequest request) {
        log.debug("Updating driver availability for driverId: {} to status: {}", driverId, request.getStatus());
        
        User user = userRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found with id: " + driverId));

        if (user.getRole() != UserRole.DRIVER) {
            throw new ResourceNotFoundException("User is not a driver");
        }

        DriverProfile driverProfile = driverProfileRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver profile not found for id: " + driverId));

        driverProfile.setStatus(request.getStatus());
        
        if (request.getLatitude() != null && request.getLongitude() != null) {
            driverProfile.setCurrentLatitude(request.getLatitude());
            driverProfile.setCurrentLongitude(request.getLongitude());
        }

        DriverProfile updatedProfile = driverProfileRepository.save(driverProfile);

        // Cache driver status in Redis
        cacheDriverStatus(driverId, updatedProfile);

        log.info("Driver availability updated successfully for driverId: {}", driverId);

        return mapToDriverProfileResponse(user, updatedProfile);
    }

    private void cacheDriverStatus(String driverId, DriverProfile driverProfile) {
        try {
            String key = DRIVER_STATUS_KEY_PREFIX + driverId;
            String value = objectMapper.writeValueAsString(driverProfile);
            redisTemplate.opsForValue().set(key, value, DRIVER_STATUS_TTL, TimeUnit.HOURS);
            log.debug("Driver status cached in Redis for driverId: {}", driverId);
        } catch (JsonProcessingException e) {
            log.error("Error caching driver status in Redis: {}", e.getMessage());
        }
    }

    private DriverProfileResponse mapToDriverProfileResponse(User user, DriverProfile driverProfile) {
        return DriverProfileResponse.builder()
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .photoUrl(user.getPhotoUrl())
                .rating(user.getRating())
                .totalRides(user.getTotalRides())
                .licenseNumber(driverProfile.getLicenseNumber())
                .vehicleType(driverProfile.getVehicleType())
                .vehicleModel(driverProfile.getVehicleModel())
                .vehiclePlate(driverProfile.getVehiclePlate())
                .status(driverProfile.getStatus())
                .currentLatitude(driverProfile.getCurrentLatitude())
                .currentLongitude(driverProfile.getCurrentLongitude())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
