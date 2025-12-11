package com.quickride.matching.controller;

import com.quickride.matching.dto.DriverLocationRequest;
import com.quickride.matching.dto.DriverLocationResponse;
import com.quickride.matching.service.DriverLocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/drivers")
@RequiredArgsConstructor
public class DriverLocationController {

    private final DriverLocationService driverLocationService;

    @PostMapping("/location")
    public ResponseEntity<DriverLocationResponse> updateDriverLocation(
            @RequestHeader("X-User-Id") String driverId,
            @Valid @RequestBody DriverLocationRequest request) {
        log.info("POST /drivers/location - Updating location for driverId: {}", driverId);
        DriverLocationResponse response = driverLocationService.updateDriverLocation(driverId, request);
        return ResponseEntity.ok(response);
    }
}
