package com.quickride.redis.repository;

import com.quickride.redis.model.DriverLocation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Repository for managing driver locations using Redis geospatial features.
 * Supports proximity-based queries for driver matching.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DriverLocationRepository {

    private static final String DRIVER_LOCATION_KEY = "drivers:locations";
    private static final String DRIVER_DATA_KEY_PREFIX = "driver:";
    private static final long DRIVER_LOCATION_TTL_MINUTES = 30;

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * Save or update driver location in Redis using geospatial index.
     * Also stores driver metadata separately with TTL.
     */
    public void saveDriverLocation(DriverLocation driverLocation) {
        try {
            GeoOperations<String, Object> geoOps = redisTemplate.opsForGeo();
            
            // Add to geospatial index
            Point point = new Point(driverLocation.getLongitude(), driverLocation.getLatitude());
            geoOps.add(DRIVER_LOCATION_KEY, point, driverLocation.getDriverId());
            
            // Store driver metadata
            String driverKey = DRIVER_DATA_KEY_PREFIX + driverLocation.getDriverId();
            redisTemplate.opsForValue().set(driverKey, driverLocation, 
                DRIVER_LOCATION_TTL_MINUTES, TimeUnit.MINUTES);
            
            log.debug("Saved driver location for driverId: {}", driverLocation.getDriverId());
        } catch (Exception e) {
            log.error("Error saving driver location for driverId: {}", 
                driverLocation.getDriverId(), e);
            throw new RuntimeException("Failed to save driver location", e);
        }
    }

    /**
     * Find nearby drivers within specified radius (in kilometers).
     * Returns drivers sorted by distance.
     */
    public List<DriverLocation> findNearbyDrivers(double latitude, double longitude, 
                                                   double radiusKm) {
        try {
            GeoOperations<String, Object> geoOps = redisTemplate.opsForGeo();
            
            Point center = new Point(longitude, latitude);
            Distance radius = new Distance(radiusKm, RedisGeoCommands.DistanceUnit.KILOMETERS);
            Circle area = new Circle(center, radius);
            
            // Query nearby drivers
            GeoResults<RedisGeoCommands.GeoLocation<Object>> results = 
                geoOps.radius(DRIVER_LOCATION_KEY, area);
            
            if (results == null) {
                return List.of();
            }
            
            // Fetch driver metadata for each result
            return results.getContent().stream()
                .map(result -> {
                    String driverId = (String) result.getContent().getName();
                    return getDriverLocation(driverId);
                })
                .filter(driver -> driver != null && "AVAILABLE".equals(driver.getStatus()))
                .collect(Collectors.toList());
                
        } catch (Exception e) {
            log.error("Error finding nearby drivers at ({}, {}) within {}km", 
                latitude, longitude, radiusKm, e);
            return List.of();
        }
    }

    /**
     * Get driver location by driver ID.
     */
    public DriverLocation getDriverLocation(String driverId) {
        try {
            String driverKey = DRIVER_DATA_KEY_PREFIX + driverId;
            Object result = redisTemplate.opsForValue().get(driverKey);
            return result != null ? (DriverLocation) result : null;
        } catch (Exception e) {
            log.error("Error getting driver location for driverId: {}", driverId, e);
            return null;
        }
    }

    /**
     * Remove driver from geospatial index and delete metadata.
     * Used when driver goes offline.
     */
    public void removeDriverLocation(String driverId) {
        try {
            GeoOperations<String, Object> geoOps = redisTemplate.opsForGeo();
            geoOps.remove(DRIVER_LOCATION_KEY, driverId);
            
            String driverKey = DRIVER_DATA_KEY_PREFIX + driverId;
            redisTemplate.delete(driverKey);
            
            log.debug("Removed driver location for driverId: {}", driverId);
        } catch (Exception e) {
            log.error("Error removing driver location for driverId: {}", driverId, e);
        }
    }

    /**
     * Update driver status (AVAILABLE, BUSY, OFFLINE).
     * If status is OFFLINE, removes driver from geospatial index.
     */
    public void updateDriverStatus(String driverId, String status) {
        try {
            DriverLocation driver = getDriverLocation(driverId);
            if (driver != null) {
                driver.setStatus(status);
                
                if ("OFFLINE".equals(status)) {
                    removeDriverLocation(driverId);
                } else {
                    saveDriverLocation(driver);
                }
                
                log.debug("Updated driver status for driverId: {} to {}", driverId, status);
            }
        } catch (Exception e) {
            log.error("Error updating driver status for driverId: {}", driverId, e);
        }
    }

    /**
     * Get count of available drivers in a specific area.
     */
    public long countNearbyDrivers(double latitude, double longitude, double radiusKm) {
        try {
            List<DriverLocation> drivers = findNearbyDrivers(latitude, longitude, radiusKm);
            return drivers.size();
        } catch (Exception e) {
            log.error("Error counting nearby drivers", e);
            return 0;
        }
    }
}
