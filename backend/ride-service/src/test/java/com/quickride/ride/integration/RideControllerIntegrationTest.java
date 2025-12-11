package com.quickride.ride.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickride.ride.dto.CreateRideRequest;
import com.quickride.ride.dto.UpdateRideStatusRequest;
import com.quickride.ride.entity.Ride;
import com.quickride.ride.enums.RideStatus;
import com.quickride.ride.repository.RideRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
class RideControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Ride testRide;

    @BeforeEach
    void setUp() {
        testRide = Ride.builder()
                .id("ride-123")
                .riderId("rider-123")
                .driverId("driver-123")
                .pickupLatitude(37.7749)
                .pickupLongitude(-122.4194)
                .pickupAddress("123 Main St, San Francisco, CA")
                .dropoffLatitude(37.7849)
                .dropoffLongitude(-122.4094)
                .dropoffAddress("456 Oak St, San Francisco, CA")
                .status(RideStatus.REQUESTED)
                .estimatedFare(BigDecimal.valueOf(15.50))
                .actualFare(BigDecimal.valueOf(16.00))
                .distance(5.2)
                .estimatedDuration(15)
                .actualDuration(18)
                .createdAt(LocalDateTime.now())
                .build();
        
        rideRepository.save(testRide);
    }

    @Test
    void createRide_WithValidRequest_ShouldCreateRide() throws Exception {
        CreateRideRequest request = CreateRideRequest.builder()
                .riderId("rider-456")
                .pickupLatitude(37.7749)
                .pickupLongitude(-122.4194)
                .pickupAddress("789 Pine St, San Francisco, CA")
                .dropoffLatitude(37.7849)
                .dropoffLongitude(-122.4094)
                .dropoffAddress("321 Elm St, San Francisco, CA")
                .build();

        mockMvc.perform(post("/rides")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.riderId").value("rider-456"))
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andExpect(jsonPath("$.pickupAddress").value("789 Pine St, San Francisco, CA"));
    }

    @Test
    void createRide_WithInvalidCoordinates_ShouldReturn400() throws Exception {
        CreateRideRequest request = CreateRideRequest.builder()
                .riderId("rider-456")
                .pickupLatitude(200.0) // Invalid latitude
                .pickupLongitude(-122.4194)
                .pickupAddress("789 Pine St, San Francisco, CA")
                .dropoffLatitude(37.7849)
                .dropoffLongitude(-122.4094)
                .dropoffAddress("321 Elm St, San Francisco, CA")
                .build();

        mockMvc.perform(post("/rides")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getRide_WithValidRideId_ShouldReturnRide() throws Exception {
        mockMvc.perform(get("/rides/{rideId}", testRide.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testRide.getId()))
                .andExpect(jsonPath("$.riderId").value(testRide.getRiderId()))
                .andExpect(jsonPath("$.status").value("REQUESTED"));
    }

    @Test
    void updateRideStatus_WithValidTransition_ShouldUpdateStatus() throws Exception {
        UpdateRideStatusRequest request = UpdateRideStatusRequest.builder()
                .status(RideStatus.ASSIGNED)
                .driverId("driver-456")
                .build();

        mockMvc.perform(put("/rides/{rideId}/status", testRide.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.driverId").value("driver-456"));
    }

    @Test
    void updateRideStatus_WithInvalidTransition_ShouldReturn400() throws Exception {
        // Try to go from REQUESTED directly to COMPLETED (invalid transition)
        UpdateRideStatusRequest request = UpdateRideStatusRequest.builder()
                .status(RideStatus.COMPLETED)
                .build();

        mockMvc.perform(put("/rides/{rideId}/status", testRide.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getRideHistory_WithValidRiderId_ShouldReturnPaginatedResults() throws Exception {
        mockMvc.perform(get("/rides/history")
                .param("riderId", testRide.getRiderId())
                .param("page", "0")
                .param("size", "10")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void cancelRide_WithValidRideId_ShouldCancelRide() throws Exception {
        mockMvc.perform(put("/rides/{rideId}/cancel", testRide.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancelRide_WithCompletedRide_ShouldReturn400() throws Exception {
        // Update ride to completed status first
        testRide.setStatus(RideStatus.COMPLETED);
        rideRepository.save(testRide);

        mockMvc.perform(put("/rides/{rideId}/cancel", testRide.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }
}