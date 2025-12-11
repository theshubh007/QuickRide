package com.quickride.matching.service;

import com.quickride.matching.dto.MatchedDriverDto;
import com.quickride.matching.entity.RideAssignment;
import com.quickride.matching.enums.AssignmentStatus;
import com.quickride.matching.repository.RideAssignmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RideAssignmentServiceTest {

    @Mock
    private RideAssignmentRepository rideAssignmentRepository;

    @Mock
    private DriverMatchingService driverMatchingService;

    @Mock
    private KafkaProducerService kafkaProducerService;

    @InjectMocks
    private RideAssignmentService rideAssignmentService;

    private MatchedDriverDto matchedDriver;
    private RideAssignment testAssignment;

    @BeforeEach
    void setUp() {
        matchedDriver = MatchedDriverDto.builder()
                .driverId("driver-123")
                .latitude(37.7749)
                .longitude(-122.4194)
                .vehicleType("SEDAN")
                .rating(4.8)
                .acceptanceRate(0.95)
                .distance(1.2)
                .score(3.8)
                .build();

        testAssignment = RideAssignment.builder()
                .id("assignment-123")
                .rideId("ride-123")
                .driverId("driver-123")
                .attemptNumber(1)
                .status(AssignmentStatus.PENDING)
                .assignedAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusSeconds(60))
                .build();
    }

    @Test
    void assignRideToDriver_WithAvailableDriver_ShouldCreateAssignment() {
        // Given
        when(driverMatchingService.findBestDriver(anyDouble(), anyDouble(), anyString()))
                .thenReturn(matchedDriver);
        when(rideAssignmentRepository.save(any(RideAssignment.class)))
                .thenReturn(testAssignment);

        // When
        RideAssignment result = rideAssignmentService.assignRideToDriver(
                "ride-123", 37.7749, -122.4194, "SEDAN");

        // Then
        assertNotNull(result);
        assertEquals("ride-123", result.getRideId());
        assertEquals("driver-123", result.getDriverId());
        assertEquals(AssignmentStatus.PENDING, result.getStatus());
        verify(kafkaProducerService).publishRideAssignedEvent(any(RideAssignment.class));
    }

    @Test
    void assignRideToDriver_WithNoAvailableDriver_ShouldReturnNull() {
        // Given
        when(driverMatchingService.findBestDriver(anyDouble(), anyDouble(), anyString()))
                .thenReturn(null);

        // When
        RideAssignment result = rideAssignmentService.assignRideToDriver(
                "ride-123", 37.7749, -122.4194, "SEDAN");

        // Then
        assertNull(result);
        verify(rideAssignmentRepository, never()).save(any());
        verify(kafkaProducerService, never()).publishRideAssignedEvent(any());
    }

    @Test
    void acceptRideAssignment_WithValidAssignment_ShouldUpdateStatus() {
        // Given
        when(rideAssignmentRepository.findById(anyString()))
                .thenReturn(Optional.of(testAssignment));
        when(rideAssignmentRepository.save(any(RideAssignment.class)))
                .thenReturn(testAssignment);

        // When
        boolean result = rideAssignmentService.acceptRideAssignment("assignment-123", "driver-123");

        // Then
        assertTrue(result);
        assertEquals(AssignmentStatus.ACCEPTED, testAssignment.getStatus());
        assertNotNull(testAssignment.getAcceptedAt());
        verify(kafkaProducerService).publishRideAcceptedEvent(testAssignment);
    }

    @Test
    void acceptRideAssignment_WithWrongDriver_ShouldReturnFalse() {
        // Given
        when(rideAssignmentRepository.findById(anyString()))
                .thenReturn(Optional.of(testAssignment));

        // When
        boolean result = rideAssignmentService.acceptRideAssignment("assignment-123", "wrong-driver");

        // Then
        assertFalse(result);
        assertEquals(AssignmentStatus.PENDING, testAssignment.getStatus());
        verify(kafkaProducerService, never()).publishRideAcceptedEvent(any());
    }

    @Test
    void rejectRideAssignment_WithValidAssignment_ShouldUpdateStatusAndReassign() {
        // Given
        when(rideAssignmentRepository.findById(anyString()))
                .thenReturn(Optional.of(testAssignment));
        when(rideAssignmentRepository.save(any(RideAssignment.class)))
                .thenReturn(testAssignment);
        when(rideAssignmentRepository.findByRideIdOrderByAttemptNumberDesc(anyString()))
                .thenReturn(Arrays.asList(testAssignment));

        // Mock next best driver for reassignment
        MatchedDriverDto nextDriver = MatchedDriverDto.builder()
                .driverId("driver-456")
                .latitude(37.7759)
                .longitude(-122.4184)
                .vehicleType("SEDAN")
                .rating(4.5)
                .acceptanceRate(0.85)
                .distance(2.1)
                .score(2.5)
                .build();
        when(driverMatchingService.findBestDriver(anyDouble(), anyDouble(), anyString()))
                .thenReturn(nextDriver);

        // When
        boolean result = rideAssignmentService.rejectRideAssignment("assignment-123", "driver-123");

        // Then
        assertTrue(result);
        assertEquals(AssignmentStatus.REJECTED, testAssignment.getStatus());
        assertNotNull(testAssignment.getRejectedAt());
        verify(rideAssignmentRepository, times(2)).save(any(RideAssignment.class)); // Reject + new assignment
    }

    @Test
    void rejectRideAssignment_WithMaxAttempts_ShouldNotReassign() {
        // Given
        testAssignment.setAttemptNumber(3); // Max attempts reached
        when(rideAssignmentRepository.findById(anyString()))
                .thenReturn(Optional.of(testAssignment));
        when(rideAssignmentRepository.save(any(RideAssignment.class)))
                .thenReturn(testAssignment);
        when(rideAssignmentRepository.findByRideIdOrderByAttemptNumberDesc(anyString()))
                .thenReturn(Arrays.asList(testAssignment));

        // When
        boolean result = rideAssignmentService.rejectRideAssignment("assignment-123", "driver-123");

        // Then
        assertTrue(result);
        assertEquals(AssignmentStatus.REJECTED, testAssignment.getStatus());
        verify(kafkaProducerService).publishRideAssignmentFailedEvent("ride-123", "Max assignment attempts reached");
        verify(rideAssignmentRepository, times(1)).save(any(RideAssignment.class)); // Only reject, no reassignment
    }

    @Test
    void handleAssignmentTimeout_WithPendingAssignment_ShouldReassign() {
        // Given
        testAssignment.setExpiresAt(LocalDateTime.now().minusMinutes(1)); // Expired
        when(rideAssignmentRepository.findById(anyString()))
                .thenReturn(Optional.of(testAssignment));
        when(rideAssignmentRepository.save(any(RideAssignment.class)))
                .thenReturn(testAssignment);
        when(rideAssignmentRepository.findByRideIdOrderByAttemptNumberDesc(anyString()))
                .thenReturn(Arrays.asList(testAssignment));

        // Mock next best driver
        MatchedDriverDto nextDriver = MatchedDriverDto.builder()
                .driverId("driver-789")
                .latitude(37.7739)
                .longitude(-122.4204)
                .vehicleType("SEDAN")
                .rating(4.9)
                .acceptanceRate(0.98)
                .distance(0.8)
                .score(4.5)
                .build();
        when(driverMatchingService.findBestDriver(anyDouble(), anyDouble(), anyString()))
                .thenReturn(nextDriver);

        // When
        rideAssignmentService.handleAssignmentTimeout("assignment-123");

        // Then
        assertEquals(AssignmentStatus.TIMEOUT, testAssignment.getStatus());
        verify(rideAssignmentRepository, times(2)).save(any(RideAssignment.class)); // Timeout + new assignment
    }

    @Test
    void getActiveAssignmentForRide_WithActiveAssignment_ShouldReturnAssignment() {
        // Given
        when(rideAssignmentRepository.findByRideIdOrderByAttemptNumberDesc(anyString()))
                .thenReturn(Arrays.asList(testAssignment));

        // When
        Optional<RideAssignment> result = rideAssignmentService.getActiveAssignmentForRide("ride-123");

        // Then
        assertTrue(result.isPresent());
        assertEquals(testAssignment.getId(), result.get().getId());
    }

    @Test
    void getActiveAssignmentForRide_WithNoActiveAssignment_ShouldReturnEmpty() {
        // Given
        RideAssignment completedAssignment = RideAssignment.builder()
                .id("assignment-123")
                .rideId("ride-123")
                .driverId("driver-123")
                .status(AssignmentStatus.ACCEPTED)
                .build();
        
        when(rideAssignmentRepository.findByRideIdOrderByAttemptNumberDesc(anyString()))
                .thenReturn(Arrays.asList(completedAssignment));

        // When
        Optional<RideAssignment> result = rideAssignmentService.getActiveAssignmentForRide("ride-123");

        // Then
        assertFalse(result.isPresent());
    }
}