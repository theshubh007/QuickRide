package com.quickride.mapbox.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickride.mapbox.model.Coordinates;
import com.quickride.mapbox.model.RouteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Service for caching frequently requested routes in Redis
 * Requirements: 5.3
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RouteCacheService {
    
    private static final String ROUTE_CACHE_PREFIX = "route:";
    private static final Duration CACHE_TTL = Duration.ofHours(24);
    
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    private final MapboxService mapboxService;
    
    /**
     * Get route from cache or calculate and cache it
     */
    public RouteResult getRoute(Coordinates pickup, Coordinates dropoff) {
        String cacheKey = generateCacheKey(pickup, dropoff);
        
        // Try to get from cache
        String cachedRoute = redisTemplate.opsForValue().get(cacheKey);
        if (cachedRoute != null) {
            try {
                log.debug("Route cache hit for key: {}", cacheKey);
                return objectMapper.readValue(cachedRoute, RouteResult.class);
            } catch (JsonProcessingException e) {
                log.warn("Failed to deserialize cached route, will recalculate", e);
                redisTemplate.delete(cacheKey);
            }
        }
        
        // Cache miss - calculate route
        log.debug("Route cache miss for key: {}, calculating route", cacheKey);
        RouteResult route = mapboxService.calculateRoute(pickup, dropoff);
        
        // Cache the result
        try {
            String routeJson = objectMapper.writeValueAsString(route);
            redisTemplate.opsForValue().set(cacheKey, routeJson, CACHE_TTL);
            log.debug("Cached route with key: {}", cacheKey);
        } catch (JsonProcessingException e) {
            log.warn("Failed to cache route", e);
        }
        
        return route;
    }
    
    /**
     * Invalidate cached route
     */
    public void invalidateRoute(Coordinates pickup, Coordinates dropoff) {
        String cacheKey = generateCacheKey(pickup, dropoff);
        redisTemplate.delete(cacheKey);
        log.debug("Invalidated route cache for key: {}", cacheKey);
    }
    
    /**
     * Generate cache key from coordinates
     * Round to 4 decimal places (~11m precision) to increase cache hits
     */
    private String generateCacheKey(Coordinates pickup, Coordinates dropoff) {
        double pickupLat = Math.round(pickup.getLatitude() * 10000.0) / 10000.0;
        double pickupLng = Math.round(pickup.getLongitude() * 10000.0) / 10000.0;
        double dropoffLat = Math.round(dropoff.getLatitude() * 10000.0) / 10000.0;
        double dropoffLng = Math.round(dropoff.getLongitude() * 10000.0) / 10000.0;
        
        return String.format("%s%f,%f:%f,%f",
                ROUTE_CACHE_PREFIX,
                pickupLat, pickupLng,
                dropoffLat, dropoffLng);
    }
}
