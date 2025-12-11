package com.quickride.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Service for cache invalidation strategies.
 * Provides methods to clear specific cache entries or patterns.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CacheInvalidationService {

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * Invalidate cache entries matching a pattern.
     * Use with caution as KEYS command can be slow on large datasets.
     */
    public void invalidateByPattern(String pattern) {
        try {
            Set<String> keys = redisTemplate.keys(pattern);
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                log.info("Invalidated {} cache entries matching pattern: {}", 
                    keys.size(), pattern);
            }
        } catch (Exception e) {
            log.error("Error invalidating cache by pattern: {}", pattern, e);
        }
    }

    /**
     * Invalidate all driver location caches.
     */
    public void invalidateAllDriverLocations() {
        try {
            invalidateByPattern("driver:*");
            redisTemplate.delete("drivers:locations");
            log.info("Invalidated all driver location caches");
        } catch (Exception e) {
            log.error("Error invalidating driver locations", e);
        }
    }

    /**
     * Invalidate all user sessions.
     */
    public void invalidateAllSessions() {
        try {
            invalidateByPattern("session:*");
            invalidateByPattern("user:sessions:*");
            log.info("Invalidated all user sessions");
        } catch (Exception e) {
            log.error("Error invalidating sessions", e);
        }
    }

    /**
     * Invalidate all active rides.
     */
    public void invalidateAllActiveRides() {
        try {
            invalidateByPattern("ride:active:*");
            invalidateByPattern("rider:active:*");
            invalidateByPattern("driver:active:*");
            redisTemplate.delete("rides:active:all");
            log.info("Invalidated all active rides");
        } catch (Exception e) {
            log.error("Error invalidating active rides", e);
        }
    }

    /**
     * Invalidate specific user's cache data.
     */
    public void invalidateUserCache(String userId) {
        try {
            invalidateByPattern("session:*");
            invalidateByPattern("user:sessions:" + userId);
            invalidateByPattern("rider:active:" + userId);
            log.info("Invalidated cache for userId: {}", userId);
        } catch (Exception e) {
            log.error("Error invalidating cache for userId: {}", userId, e);
        }
    }

    /**
     * Invalidate specific driver's cache data.
     */
    public void invalidateDriverCache(String driverId) {
        try {
            invalidateByPattern("driver:" + driverId + "*");
            invalidateByPattern("driver:active:" + driverId);
            log.info("Invalidated cache for driverId: {}", driverId);
        } catch (Exception e) {
            log.error("Error invalidating cache for driverId: {}", driverId, e);
        }
    }

    /**
     * Invalidate specific ride cache.
     */
    public void invalidateRideCache(String rideId) {
        try {
            redisTemplate.delete("ride:active:" + rideId);
            log.info("Invalidated cache for rideId: {}", rideId);
        } catch (Exception e) {
            log.error("Error invalidating cache for rideId: {}", rideId, e);
        }
    }

    /**
     * Clear all cache (use with extreme caution).
     */
    public void clearAllCache() {
        try {
            redisTemplate.getConnectionFactory().getConnection().flushDb();
            log.warn("Cleared all Redis cache");
        } catch (Exception e) {
            log.error("Error clearing all cache", e);
        }
    }

    /**
     * Get cache statistics.
     */
    public CacheStats getCacheStats() {
        try {
            long driverCount = countKeys("driver:*");
            long sessionCount = countKeys("session:*");
            long activeRideCount = countKeys("ride:active:*");
            
            return CacheStats.builder()
                .driverLocationCount(driverCount)
                .sessionCount(sessionCount)
                .activeRideCount(activeRideCount)
                .build();
        } catch (Exception e) {
            log.error("Error getting cache stats", e);
            return CacheStats.builder().build();
        }
    }

    private long countKeys(String pattern) {
        Set<String> keys = redisTemplate.keys(pattern);
        return keys != null ? keys.size() : 0;
    }

    /**
     * Cache statistics data class.
     */
    @lombok.Data
    @lombok.Builder
    public static class CacheStats {
        private long driverLocationCount;
        private long sessionCount;
        private long activeRideCount;
    }
}
