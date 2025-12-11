package com.quickride.mapbox.integration;

import com.quickride.mapbox.dto.GeocodingResult;
import com.quickride.mapbox.dto.RouteResult;
import com.quickride.mapbox.service.MapboxService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClientException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class MapboxServiceIntegrationTest {

    @Autowired
    private MapboxService mapboxService;

    private static final double SF_LAT = 37.7749;
    private static final double SF_LNG = -122.4194;
    private static final double OAKLAND_LAT = 37.8044;
    private static final double OAKLAND_LNG = -122.2711;

    @Test
    void geocodeAddress_WithValidAddress_ShouldReturnCoordinates() {
        // Given
        String address = "1600 Amphitheatre Parkway, Mountain View, CA";

        // When
        GeocodingResult result = mapboxService.geocodeAddress(address);

        // Then
        assertNotNull(result);
        assertNotNull(result.getLatitude());
        assertNotNull(result.getLongitude());
        assertTrue(result.getLatitude() > 37.0 && result.getLatitude() < 38.0); // Rough Bay Area bounds
        assertTrue(result.getLongitude() > -123.0 && result.getLongitude() < -121.0);
        assertNotNull(result.getFormattedAddress());
    }

    @Test
    void geocodeAddress_WithInvalidAddress_ShouldHandleGracefully() {
        // Given
        String invalidAddress = "This is not a real address 12345 XYZ";

        // When & Then
        assertDoesNotThrow(() -> {
            GeocodingResult result = mapboxService.geocodeAddress(invalidAddress);
            // Should either return null or throw a specific exception
            // depending on implementation
        });
    }

    @Test
    void reverseGeocode_WithValidCoordinates_ShouldReturnAddress() {
        // Given - San Francisco coordinates
        double latitude = SF_LAT;
        double longitude = SF_LNG;

        // When
        String address = mapboxService.reverseGeocode(latitude, longitude);

        // Then
        assertNotNull(address);
        assertFalse(address.trim().isEmpty());
        assertTrue(address.toLowerCase().contains("san francisco") || 
                  address.toLowerCase().contains("sf"));
    }

    @Test
    void reverseGeocode_WithInvalidCoordinates_ShouldHandleGracefully() {
        // Given - Invalid coordinates (middle of ocean)
        double latitude = 0.0;
        double longitude = 0.0;

        // When & Then
        assertDoesNotThrow(() -> {
            String address = mapboxService.reverseGeocode(latitude, longitude);
            // Should handle gracefully, might return null or generic address
        });
    }

    @Test
    void calculateRoute_WithValidCoordinates_ShouldReturnRoute() {
        // Given - San Francisco to Oakland
        double pickupLat = SF_LAT;
        double pickupLng = SF_LNG;
        double dropoffLat = OAKLAND_LAT;
        double dropoffLng = OAKLAND_LNG;

        // When
        RouteResult result = mapboxService.calculateRoute(
                pickupLat, pickupLng, dropoffLat, dropoffLng);

        // Then
        assertNotNull(result);
        assertTrue(result.getDistance() > 0);
        assertTrue(result.getDuration() > 0);
        assertNotNull(result.getGeometry());
        assertFalse(result.getGeometry().isEmpty());
        
        // Reasonable bounds for SF to Oakland route
        assertTrue(result.getDistance() > 10.0 && result.getDistance() < 50.0); // km
        assertTrue(result.getDuration() > 15 && result.getDuration() < 120); // minutes
    }

    @Test
    void calculateRoute_WithSamePickupAndDropoff_ShouldReturnMinimalRoute() {
        // Given - Same pickup and dropoff
        double latitude = SF_LAT;
        double longitude = SF_LNG;

        // When
        RouteResult result = mapboxService.calculateRoute(
                latitude, longitude, latitude, longitude);

        // Then
        assertNotNull(result);
        assertTrue(result.getDistance() >= 0);
        assertTrue(result.getDuration() >= 0);
        // Distance should be very small for same location
        assertTrue(result.getDistance() < 1.0);
    }

    @Test
    void calculateRoute_WithVeryFarLocations_ShouldHandleGracefully() {
        // Given - San Francisco to New York (very far)
        double sfLat = SF_LAT;
        double sfLng = SF_LNG;
        double nyLat = 40.7128;
        double nyLng = -74.0060;

        // When & Then
        assertDoesNotThrow(() -> {
            RouteResult result = mapboxService.calculateRoute(sfLat, sfLng, nyLat, nyLng);
            // Should either return a route or handle the long distance gracefully
            if (result != null) {
                assertTrue(result.getDistance() > 1000); // Should be very long distance
            }
        });
    }

    @Test
    void calculateETA_WithValidRoute_ShouldReturnReasonableTime() {
        // Given
        double pickupLat = SF_LAT;
        double pickupLng = SF_LNG;
        double dropoffLat = OAKLAND_LAT;
        double dropoffLng = OAKLAND_LNG;

        // When
        int eta = mapboxService.calculateETA(pickupLat, pickupLng, dropoffLat, dropoffLng);

        // Then
        assertTrue(eta > 0);
        assertTrue(eta < 300); // Should be less than 5 hours for Bay Area travel
    }

    @Test
    void getDirections_WithValidCoordinates_ShouldReturnSteps() {
        // Given
        double pickupLat = SF_LAT;
        double pickupLng = SF_LNG;
        double dropoffLat = OAKLAND_LAT;
        double dropoffLng = OAKLAND_LNG;

        // When
        var directions = mapboxService.getDirections(pickupLat, pickupLng, dropoffLat, dropoffLng);

        // Then
        assertNotNull(directions);
        assertFalse(directions.isEmpty());
        
        // Check that directions contain reasonable steps
        directions.forEach(step -> {
            assertNotNull(step.getInstruction());
            assertFalse(step.getInstruction().trim().isEmpty());
            assertTrue(step.getDistance() >= 0);
            assertTrue(step.getDuration() >= 0);
        });
    }

    @Test
    void mapboxService_ShouldHandleRateLimiting() {
        // Given - Make multiple rapid requests to test rate limiting
        String address = "San Francisco, CA";

        // When & Then - Should handle rate limiting gracefully
        assertDoesNotThrow(() -> {
            for (int i = 0; i < 5; i++) {
                GeocodingResult result = mapboxService.geocodeAddress(address);
                // Small delay to avoid overwhelming the service
                Thread.sleep(100);
            }
        });
    }

    @Test
    void mapboxService_ShouldHandleNetworkErrors() {
        // This test would require mocking network failures
        // For now, we'll test that the service doesn't crash on errors
        
        // Given - Invalid coordinates that might cause API errors
        double invalidLat = 999.0;
        double invalidLng = 999.0;

        // When & Then
        assertDoesNotThrow(() -> {
            try {
                mapboxService.calculateRoute(invalidLat, invalidLng, SF_LAT, SF_LNG);
            } catch (RestClientException e) {
                // Expected for invalid coordinates
                assertTrue(e.getMessage().contains("400") || 
                          e.getMessage().contains("Invalid"));
            }
        });
    }
}