package com.quickride.ride.controller;

import com.quickride.ride.dto.CreateRideRequest;
import com.quickride.ride.dto.RideResponse;
import com.quickride.ride.service.RideService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/rides")
@RequiredArgsConstructor
public class RideController {

    private final RideService rideService;

    @PostMapping
    public ResponseEntity<RideResponse> createRide(
            @RequestHeader("X-User-Id") String riderId,
            @Valid @RequestBody CreateRideRequest request) {
        log.info("POST /rides - Creating ride for riderId: {}", riderId);
        RideResponse response = rideService.createRide(riderId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}


    @PutMapping("/{rideId}/status")
    public ResponseEntity<RideResponse> updateRideStatus(
            @PathVariable String rideId,
            @Valid @RequestBody com.quickride.ride.dto.UpdateRideStatusRequest request) {
        log.info("PUT /rides/{}/status - Updating ride status to: {}", rideId, request.getStatus());
        RideResponse response = rideService.updateRideStatus(rideId, request);
        return ResponseEntity.ok(response);
    }


    @GetMapping("/{rideId}")
    public ResponseEntity<RideResponse> getRideById(@PathVariable String rideId) {
        log.info("GET /rides/{} - Fetching ride details", rideId);
        RideResponse response = rideService.getRideById(rideId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history")
    public ResponseEntity<com.quickride.ride.dto.RideHistoryResponse> getRideHistory(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        log.info("GET /rides/history - Fetching ride history for userId: {}", userId);
        com.quickride.ride.dto.RideHistoryResponse response = rideService.getRideHistory(
                userId, page, size, status, startDate, endDate);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/stats")
    public ResponseEntity<com.quickride.ride.dto.RideStatsResponse> getRideStats(
            @RequestHeader("X-User-Id") String userId) {
        log.info("GET /rides/stats - Fetching ride statistics for userId: {}", userId);
        com.quickride.ride.dto.RideStatsResponse response = rideService.getRideStats(userId);
        return ResponseEntity.ok(response);
    }


    @PutMapping("/{rideId}/cancel")
    public ResponseEntity<RideResponse> cancelRide(
            @PathVariable String rideId,
            @RequestHeader("X-User-Id") String userId) {
        log.info("PUT /rides/{}/cancel - Cancelling ride by userId: {}", rideId, userId);
        RideResponse response = rideService.cancelRide(rideId, userId);
        return ResponseEntity.ok(response);
    }
