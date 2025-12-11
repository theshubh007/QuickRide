package com.quickride.redis.repository;

import com.quickride.redis.model.ActiveRide;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Repository for managing active rides in Redis cache.
 * Provides fast access to ride data during active trips.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ActiveRideRepository {

    private static final String ACTIVE_RIDE_KEY_PREFIX = "ride:active:";
    private static final String RIDER_ACTIVE_RIDE_KEY_PREFIX = "rider:active:";
    private static final String DRIVER_ACTIVE_RIDE_KEY_PREFIX = "driver:active:";
    private static final String ALL_ACTIVE_RIDES_KEY = "rides:active:all";
    private static final long ACTIVE_RIDE_TTL_HOURS = 24;

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * Save or update active ride in cache.
     * Maintains indexes for quick lookup by rider and driver.
     */
    public void saveActiveRide(ActiveRide ride) {
        try {
            String rideKey = ACTIVE_RIDE_KEY_PREFIX + ride.getRideId();
            String riderKey = RIDER_ACTIVE_RIDE_KEY_PREFIX + ride.getRiderId();
            
            // Store ride data
            redisTemplate.opsForValue().set(rideKey, ride, 
                ACTIVE_RIDE_TTL_HOURS, TimeUnit.HOURS);
            
            // Index by rider
            redisTemplate.opsForValue().set(riderKey, ride.getRideId(), 
                ACTIVE_RIDE_TTL_HOURS, TimeUnit.HOURS);
            
            // Index by driver if assigned
            if (ride.getDriverId() != null) {
                String driverKey = DRIVER_ACTIVE_RIDE_KEY_PREFIX + ride.getDriverId();
                redisTemplate.opsForValue().set(driverKey, ride.getRideId(), 
                    ACTIVE_RIDE_TTL_HOURS, TimeUnit.HOURS);
            }
            
            // Add to set of all active rides
            redisTemplate.opsForSet().add(ALL_ACTIVE_RIDES_KEY, ride.getRideId());
            redisTemplate.expire(ALL_ACTIVE_RIDES_KEY, ACTIVE_RIDE_TTL_HOURS, TimeUnit.HOURS);
            
            log.debug("Saved active ride: {}", ride.getRideId());
        } catch (Exception e) {
            log.error("Error saving active ride: {}", ride.getRideId(), e);
            throw new RuntimeException("Failed to save active ride", e);
        }
    }

    /**
     * Get active ride by ride ID.
     */
    public ActiveRide getActiveRide(String rideId) {
        try {
            String rideKey = ACTIVE_RIDE_KEY_PREFIX + rideId;
            Object result = redisTemplate.opsForValue().get(rideKey);
            return result != null ? (ActiveRide) result : null;
        } catch (Exception e) {
            log.error("Error getting active ride: {}", rideId, e);
            return null;
        }
    }

    /**
     * Get active ride for a rider.
     */
    public ActiveRide getActiveRideByRider(String riderId) {
        try {
            String riderKey = RIDER_ACTIVE_RIDE_KEY_PREFIX + riderId;
            String rideId = (String) redisTemplate.opsForValue().get(riderKey);
            
            if (rideId != null) {
                return getActiveRide(rideId);
            }
            return null;
        } catch (Exception e) {
            log.error("Error getting active ride for rider: {}", riderId, e);
            return null;
        }
    }

    /**
     * Get active ride for a driver.
     */
    public ActiveRide getActiveRideByDriver(String driverId) {
        try {
            String driverKey = DRIVER_ACTIVE_RIDE_KEY_PREFIX + driverId;
            String rideId = (String) redisTemplate.opsForValue().get(driverKey);
            
            if (rideId != null) {
                return getActiveRide(rideId);
            }
            return null;
        } catch (Exception e) {
            log.error("Error getting active ride for driver: {}", driverId, e);
            return null;
        }
    }

    /**
     * Update ride status.
     */
    public void updateRideStatus(String rideId, String status) {
        try {
            ActiveRide ride = getActiveRide(rideId);
            if (ride != null) {
                ride.setStatus(status);
                saveActiveRide(ride);
                log.debug("Updated ride status: {} to {}", rideId, status);
            }
        } catch (Exception e) {
            log.error("Error updating ride status: {}", rideId, e);
        }
    }

    /**
     * Remove active ride from cache.
     * Called when ride is completed or cancelled.
     */
    public void removeActiveRide(String rideId) {
        try {
            ActiveRide ride = getActiveRide(rideId);
            if (ride != null) {
                String rideKey = ACTIVE_RIDE_KEY_PREFIX + rideId;
                String riderKey = RIDER_ACTIVE_RIDE_KEY_PREFIX + ride.getRiderId();
                
                // Delete ride data
                redisTemplate.delete(rideKey);
                
                // Delete rider index
                redisTemplate.delete(riderKey);
                
                // Delete driver index if exists
                if (ride.getDriverId() != null) {
                    String driverKey = DRIVER_ACTIVE_RIDE_KEY_PREFIX + ride.getDriverId();
                    redisTemplate.delete(driverKey);
                }
                
                // Remove from active rides set
                redisTemplate.opsForSet().remove(ALL_ACTIVE_RIDES_KEY, rideId);
                
                log.debug("Removed active ride: {}", rideId);
            }
        } catch (Exception e) {
            log.error("Error removing active ride: {}", rideId, e);
        }
    }

    /**
     * Check if rider has an active ride.
     */
    public boolean hasActiveRide(String riderId) {
        try {
            String riderKey = RIDER_ACTIVE_RIDE_KEY_PREFIX + riderId;
            return redisTemplate.hasKey(riderKey);
        } catch (Exception e) {
            log.error("Error checking active ride for rider: {}", riderId, e);
            return false;
        }
    }

    /**
     * Check if driver has an active ride.
     */
    public boolean driverHasActiveRide(String driverId) {
        try {
            String driverKey = DRIVER_ACTIVE_RIDE_KEY_PREFIX + driverId;
            return redisTemplate.hasKey(driverKey);
        } catch (Exception e) {
            log.error("Error checking active ride for driver: {}", driverId, e);
            return false;
        }
    }

    /**
     * Get all active ride IDs.
     */
    public List<String> getAllActiveRideIds() {
        try {
            Set<Object> rideIds = redisTemplate.opsForSet().members(ALL_ACTIVE_RIDES_KEY);
            if (rideIds != null) {
                return rideIds.stream()
                    .map(Object::toString)
                    .toList();
            }
            return List.of();
        } catch (Exception e) {
            log.error("Error getting all active ride IDs", e);
            return List.of();
        }
    }

    /**
     * Get count of all active rides.
     */
    public long getActiveRideCount() {
        try {
            Long count = redisTemplate.opsForSet().size(ALL_ACTIVE_RIDES_KEY);
            return count != null ? count : 0;
        } catch (Exception e) {
            log.error("Error getting active ride count", e);
            return 0;
        }
    }

    /**
     * Get all active rides (use with caution for large datasets).
     */
    public List<ActiveRide> getAllActiveRides() {
        try {
            List<String> rideIds = getAllActiveRideIds();
            List<ActiveRide> rides = new ArrayList<>();
            
            for (String rideId : rideIds) {
                ActiveRide ride = getActiveRide(rideId);
                if (ride != null) {
                    rides.add(ride);
                }
            }
            
            return rides;
        } catch (Exception e) {
            log.error("Error getting all active rides", e);
            return List.of();
        }
    }
}
