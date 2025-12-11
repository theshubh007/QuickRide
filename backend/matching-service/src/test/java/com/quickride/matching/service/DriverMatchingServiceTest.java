package com.quickride.matching.service;

import com.quickride.matching.dto.DriverLocationDto;
import com.quickride.matching.dto.MatchedDriverDto;
import com.quickride.redis.repository.DriverLocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverMatchingServiceTest {

    @Mock
    private DriverLocationRepository driverLocationRepository;

    @InjectMocks
    private DriverMatchingService driverMatchingService;

    private List<DriverLocationDto> nearbyDrivers;

    @BeforeEach
    void setUp() {
        nearbyDrivers = Arrays.asList(
            DriverLocationDto.builder()
                .driverId("driver-1")
                .latitude(37.7749)
                .longitude(-122.4194)
                .isAvailable(true)
                .vehicleType("SEDAN")
                .rating(4.8)
                .acceptanceRate(0.95)
                .distance(1.2)
                .build(),
            DriverLocationDto.builder()
                .driverId("driver-2")
                .latitude(37.7759)
                .longitude(-122.4184)
                .isAvailable(true)
                .vehicleType("SUV")
                .rating(4.5)
                .acceptanceRate(0.85)
                .distance(2.1)
                .build(),
            DriverLocationDto.builder()
                .driverId("driver-3")
                .latitude(37.7739)
                .longitude(-122.4204)
                .isAvailable(false) // Not available
                .vehicleType("SEDAN")
                .rating(4.9)
                .acceptanceRate(0.98)
                .distance(0.8)
                .build(),
            DriverLocationDto.builder()
                .driverId("driver-4")
                .latitude(37.7769)
                .longitude(-122.4174)
                .isAvailable(true)
                .vehicleType("SEDAN")
                .rating(4.2)
                .acceptanceRate(0.75)
                .distance(3.5)
                .build()
        );
    }

    @Test
    void findBestDriver_WithAvailableDrivers_ShouldReturnBestMatch() {
        // Given
        when(driverLocationRepository.findNearbyDrivers(anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(nearbyDrivers);

        // When
        MatchedDriverDto result = driverMatchingService.findBestDriver(
                37.7749, -122.4194, "SEDAN");

        // Then
        assertNotNull(result);
        assertEquals("driver-1", result.getDriverId());
        assertTrue(result.getScore() > 0);
        verify(driverLocationRepository).findNearbyDrivers(37.7749, -122.4194, 5.0);
    }

    @Test
    void findBestDriver_WithNoAvailableDrivers_ShouldReturnNull() {
        // Given - All drivers are unavailable
        List<DriverLocationDto> unavailableDrivers = Arrays.asList(
            DriverLocationDto.builder()
                .driverId("driver-1")
                .latitude(37.7749)
                .longitude(-122.4194)
                .isAvailable(false)
                .vehicleType("SEDAN")
                .rating(4.8)
                .acceptanceRate(0.95)
                .distance(1.2)
                .build()
        );
        
        when(driverLocationRepository.findNearbyDrivers(anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(unavailableDrivers);

        // When
        MatchedDriverDto result = driverMatchingService.findBestDriver(
                37.7749, -122.4194, "SEDAN");

        // Then
        assertNull(result);
    }

    @Test
    void findBestDriver_WithVehicleTypeFilter_ShouldFilterCorrectly() {
        // Given
        when(driverLocationRepository.findNearbyDrivers(anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(nearbyDrivers);

        // When - Request SUV specifically
        MatchedDriverDto result = driverMatchingService.findBestDriver(
                37.7749, -122.4194, "SUV");

        // Then
        assertNotNull(result);
        assertEquals("driver-2", result.getDriverId()); // Only SUV driver available
    }

    @Test
    void calculateDriverScore_ShouldCalculateCorrectScore() {
        // Given
        DriverLocationDto driver = nearbyDrivers.get(0); // driver-1

        // When
        double score = driverMatchingService.calculateDriverScore(driver);

        // Then
        assertTrue(score > 0);
        // Score should be: (1 / 1.2) * 4.8 * 0.95 = approximately 3.8
        assertEquals(3.8, score, 0.1);
    }

    @Test
    void calculateDriverScore_WithZeroDistance_ShouldHandleGracefully() {
        // Given
        DriverLocationDto driver = DriverLocationDto.builder()
                .driverId("driver-1")
                .latitude(37.7749)
                .longitude(-122.4194)
                .isAvailable(true)
                .vehicleType("SEDAN")
                .rating(4.8)
                .acceptanceRate(0.95)
                .distance(0.0) // Zero distance
                .build();

        // When
        double score = driverMatchingService.calculateDriverScore(driver);

        // Then
        assertTrue(score > 0);
        // Should use minimum distance to avoid division by zero
    }

    @Test
    void findNearbyDrivers_ShouldCallRepositoryWithCorrectParameters() {
        // Given
        double latitude = 37.7749;
        double longitude = -122.4194;
        double radiusKm = 5.0;

        when(driverLocationRepository.findNearbyDrivers(latitude, longitude, radiusKm))
                .thenReturn(nearbyDrivers);

        // When
        List<DriverLocationDto> result = driverMatchingService.findNearbyDrivers(
                latitude, longitude, radiusKm);

        // Then
        assertNotNull(result);
        assertEquals(4, result.size());
        verify(driverLocationRepository).findNearbyDrivers(latitude, longitude, radiusKm);
    }

    @Test
    void filterAvailableDrivers_ShouldReturnOnlyAvailableDrivers() {
        // When
        List<DriverLocationDto> availableDrivers = driverMatchingService
                .filterAvailableDrivers(nearbyDrivers);

        // Then
        assertEquals(3, availableDrivers.size()); // 3 out of 4 are available
        assertTrue(availableDrivers.stream().allMatch(DriverLocationDto::isAvailable));
    }

    @Test
    void filterByVehicleType_ShouldReturnMatchingVehicles() {
        // When
        List<DriverLocationDto> sedanDrivers = driverMatchingService
                .filterByVehicleType(nearbyDrivers, "SEDAN");

        // Then
        assertEquals(3, sedanDrivers.size()); // 3 SEDAN drivers
        assertTrue(sedanDrivers.stream()
                .allMatch(driver -> "SEDAN".equals(driver.getVehicleType())));
    }

    @Test
    void filterByVehicleType_WithAnyType_ShouldReturnAllDrivers() {
        // When
        List<DriverLocationDto> allDrivers = driverMatchingService
                .filterByVehicleType(nearbyDrivers, "ANY");

        // Then
        assertEquals(4, allDrivers.size()); // All drivers returned
    }
}