package com.quickride.matching.controller;

import com.quickride.matching.dto.AcceptRideRequest;
import com.quickride.matching.dto.AcceptRideResponse;
import com.quickride.matching.service.RideAssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/rides")
@RequiredArgsConstructor
public class RideAcceptanceController {

    private final RideAssignmentService rideAssignmentService;

    @PostMapping("/{rideId}/accept")
    public ResponseEntity<AcceptRideResponse> acceptRide(
            @PathVariable String rideId,
            @RequestHeader("X-User-Id") String driverId,
            @Valid @RequestBody AcceptRideRequest request) {
        log.info("POST /rides/{}/accept - Driver {} responding: {}", 
                rideId, driverId, request.getAccepted());

        rideAssignmentService.handleDriverResponse(rideId, driverId, request.getAccepted());

        AcceptRideResponse response = AcceptRideResponse.builder()
                .rideId(rideId)
                .driverId(driverId)
                .status(request.getAccepted() ? "ACCEPTED" : "REJECTED")
                .message(request.getAccepted() ? 
                        "Ride accepted successfully" : "Ride rejected, reassigning to another driver")
                .build();

        return ResponseEntity.ok(response);
    }
}
