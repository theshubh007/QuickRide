package com.quickride.user.controller;

import com.quickride.user.dto.DriverAvailabilityRequest;
import com.quickride.user.dto.DriverProfileResponse;
import com.quickride.user.dto.UpdateDriverProfileRequest;
import com.quickride.user.service.DriverService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/drivers")
@RequiredArgsConstructor
public class DriverController {

    private final DriverService driverService;

    @GetMapping("/{driverId}")
    public ResponseEntity<DriverProfileResponse> getDriverProfile(@PathVariable String driverId) {
        log.info("GET /drivers/{} - Fetching driver profile", driverId);
        DriverProfileResponse response = driverService.getDriverProfile(driverId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{driverId}")
    public ResponseEntity<DriverProfileResponse> updateDriverProfile(
            @PathVariable String driverId,
            @Valid @RequestBody UpdateDriverProfileRequest request) {
        log.info("PUT /drivers/{} - Updating driver profile", driverId);
        DriverProfileResponse response = driverService.updateDriverProfile(driverId, request);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/availability")
    public ResponseEntity<DriverProfileResponse> updateDriverAvailability(
            @RequestHeader("X-User-Id") String driverId,
            @Valid @RequestBody DriverAvailabilityRequest request) {
        log.info("PUT /drivers/availability - Updating driver availability for driverId: {}", driverId);
        DriverProfileResponse response = driverService.updateDriverAvailability(driverId, request);
        return ResponseEntity.ok(response);
    }
}
