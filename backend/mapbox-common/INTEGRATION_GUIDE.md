# Mapbox Common Integration Guide

This guide explains how to integrate the `mapbox-common` module into QuickRide microservices.

## Prerequisites

- Mapbox API key (sign up at https://www.mapbox.com/)
- Redis server running
- Kafka cluster running
- Spring Boot 3.2.0 or higher
- Java 17 or higher

## Step 1: Add Dependency

Add the `mapbox-common` dependency to your service's `pom.xml`:

```xml
<dependencies>
    <!-- QuickRide Mapbox Common -->
    <dependency>
        <groupId>com.quickride</groupId>
        <artifactId>mapbox-common</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

## Step 2: Configure Component Scanning

Update your main application class to scan the Mapbox common package:

```java
package com.quickride.yourservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {
    "com.quickride.yourservice",
    "com.quickride.mapbox"  // Add this line
})
public class YourServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(YourServiceApplication.class, args);
    }
}
```

## Step 3: Add Configuration

Add Mapbox configuration to your `application.yml`:

```yaml
mapbox:
  api:
    key: ${MAPBOX_API_KEY:your-api-key-here}
    base-url: https://api.mapbox.com
    geocoding-url: ${mapbox.api.base-url}/geocoding/v5/mapbox.places
    directions-url: ${mapbox.api.base-url}/directions/v5/mapbox/driving
    timeout: 5000
    retry:
      max-attempts: 2
      delay: 500

spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
```

Or use environment variables:

```bash
MAPBOX_API_KEY=your-mapbox-api-key
REDIS_HOST=quickride-redis
KAFKA_BOOTSTRAP_SERVERS=quickride-kafka:9092
```

## Step 4: Use Mapbox Services

### Example 1: Geocoding in Ride Service

```java
package com.quickride.ride.service;

import com.quickride.mapbox.model.Coordinates;
import com.quickride.mapbox.model.GeocodingResult;
import com.quickride.mapbox.service.MapboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RideService {
    
    private final MapboxService mapboxService;
    
    public void createRideFromAddress(String pickupAddress, String dropoffAddress) {
        // Convert addresses to coordinates
        GeocodingResult pickup = mapboxService.geocode(pickupAddress);
        GeocodingResult dropoff = mapboxService.geocode(dropoffAddress);
        
        Coordinates pickupCoords = pickup.getCoordinates();
        Coordinates dropoffCoords = dropoff.getCoordinates();
        
        // Create ride with coordinates
        // ...
    }
    
    public String getAddressFromCoordinates(double lat, double lng) {
        GeocodingResult result = mapboxService.reverseGeocode(lat, lng);
        return result.getAddress();
    }
}
```

### Example 2: Route Calculation in Pricing Service

```java
package com.quickride.pricing.service;

import com.quickride.mapbox.model.Coordinates;
import com.quickride.mapbox.model.RouteResult;
import com.quickride.mapbox.service.RouteCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PricingService {
    
    private final RouteCacheService routeCacheService;
    
    public double calculateFare(Coordinates pickup, Coordinates dropoff) {
        // Get route (from cache or calculate)
        RouteResult route = routeCacheService.getRoute(pickup, dropoff);
        
        double distanceKm = route.getDistance() / 1000.0;
        double durationMin = route.getDuration() / 60.0;
        
        // Calculate fare based on distance and duration
        double baseFare = 2.50;
        double perKmRate = 1.50;
        double perMinRate = 0.25;
        
        return baseFare + (distanceKm * perKmRate) + (durationMin * perMinRate);
    }
    
    public double getETA(Coordinates pickup, Coordinates dropoff) {
        RouteResult route = routeCacheService.getRoute(pickup, dropoff);
        return route.getDuration(); // in seconds
    }
}
```

### Example 3: Real-time Location Tracking in Matching Service

```java
package com.quickride.matching.service;

import com.quickride.mapbox.model.Coordinates;
import com.quickride.mapbox.model.LocationUpdate;
import com.quickride.mapbox.service.LocationTrackingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DriverLocationService {
    
    private final LocationTrackingService locationTrackingService;
    
    public void updateDriverLocation(String driverId, String rideId, 
                                     double lat, double lng, 
                                     double speed, double heading) {
        LocationUpdate update = LocationUpdate.builder()
                .driverId(driverId)
                .rideId(rideId)
                .coordinates(Coordinates.of(lat, lng))
                .timestamp(LocalDateTime.now())
                .speed(speed)
                .heading(heading)
                .build();
        
        // Publish to Kafka - will be pushed to WebSocket subscribers
        locationTrackingService.publishLocationUpdate(update);
    }
}
```

### Example 4: WebSocket Client (Frontend)

```javascript
// Connect to WebSocket
const socket = new SockJS('http://localhost:8080/ws/location');
const stompClient = Stomp.over(socket);

stompClient.connect({}, function(frame) {
    console.log('Connected: ' + frame);
    
    // Subscribe to location updates for a specific ride
    stompClient.subscribe('/topic/ride/' + rideId + '/location', function(message) {
        const locationUpdate = JSON.parse(message.body);
        
        // Update map with new driver location
        updateDriverMarker(
            locationUpdate.coordinates.latitude,
            locationUpdate.coordinates.longitude
        );
        
        console.log('Driver location updated:', locationUpdate);
    });
});

// Send location update (from driver app)
function sendLocationUpdate(driverId, rideId, lat, lng, speed, heading) {
    const update = {
        driverId: driverId,
        rideId: rideId,
        coordinates: { latitude: lat, longitude: lng },
        timestamp: new Date().toISOString(),
        speed: speed,
        heading: heading
    };
    
    stompClient.send('/app/location/update', {}, JSON.stringify(update));
}
```

### Example 5: REST API for Location Updates

```java
package com.quickride.matching.controller;

import com.quickride.mapbox.model.Coordinates;
import com.quickride.mapbox.model.LocationUpdate;
import com.quickride.mapbox.service.LocationTrackingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/drivers")
@RequiredArgsConstructor
public class DriverController {
    
    private final LocationTrackingService locationTrackingService;
    
    @PostMapping("/{driverId}/location")
    public ResponseEntity<Void> updateLocation(
            @PathVariable String driverId,
            @RequestParam String rideId,
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(required = false, defaultValue = "0") double speed,
            @RequestParam(required = false, defaultValue = "0") double heading) {
        
        LocationUpdate update = LocationUpdate.builder()
                .driverId(driverId)
                .rideId(rideId)
                .coordinates(Coordinates.of(latitude, longitude))
                .timestamp(LocalDateTime.now())
                .speed(speed)
                .heading(heading)
                .build();
        
        locationTrackingService.publishLocationUpdate(update);
        
        return ResponseEntity.ok().build();
    }
}
```

## Step 5: Error Handling

Handle Mapbox exceptions in your service:

```java
import com.quickride.mapbox.exception.GeocodingException;
import com.quickride.mapbox.exception.RouteCalculationException;

try {
    GeocodingResult result = mapboxService.geocode(address);
} catch (GeocodingException e) {
    log.error("Failed to geocode address: {}", address, e);
    // Handle error - return error response to client
}

try {
    RouteResult route = mapboxService.calculateRoute(pickup, dropoff);
} catch (RouteCalculationException e) {
    log.error("Failed to calculate route", e);
    // Handle error - use fallback or return error
}
```

## Service-Specific Integration

### Ride Service
- Use `MapboxService` to validate pickup/dropoff locations
- Use `RouteCacheService` to get route for fare estimation
- Display route on map for rider

### Pricing Service
- Use `RouteCacheService` to get distance and duration
- Calculate fare based on route metrics
- Use cached routes to reduce API calls

### Matching Service
- Use `LocationTrackingService` to publish driver location updates
- Update driver locations every 5 seconds
- Track driver movement during active rides

### Frontend Applications
- Connect to WebSocket for real-time location updates
- Subscribe to ride-specific location topics
- Update map markers as location updates arrive

## Performance Optimization

### Route Caching

Routes are automatically cached in Redis with 24-hour TTL. To manually invalidate:

```java
routeCacheService.invalidateRoute(pickup, dropoff);
```

### Batch Geocoding

For multiple addresses, geocode in parallel:

```java
List<String> addresses = Arrays.asList("Address 1", "Address 2", "Address 3");

List<CompletableFuture<GeocodingResult>> futures = addresses.stream()
    .map(address -> CompletableFuture.supplyAsync(() -> mapboxService.geocode(address)))
    .collect(Collectors.toList());

List<GeocodingResult> results = futures.stream()
    .map(CompletableFuture::join)
    .collect(Collectors.toList());
```

## Monitoring

### Health Checks

Add actuator dependency and enable health checks:

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,metrics
  health:
    redis:
      enabled: true
```

### Metrics

Monitor Mapbox API usage:
- Geocoding requests per minute
- Route calculation requests per minute
- Cache hit rate
- API error rate
- Average response time

## Troubleshooting

### Invalid API Key

If you see authentication errors:
1. Verify `MAPBOX_API_KEY` environment variable is set
2. Check API key is valid at https://account.mapbox.com/
3. Ensure API key has required scopes (geocoding, directions)

### Connection Timeout

If requests timeout:
1. Increase timeout in configuration: `mapbox.api.timeout: 10000`
2. Check network connectivity to api.mapbox.com
3. Verify firewall rules allow outbound HTTPS

### Cache Issues

If route caching isn't working:
1. Verify Redis is running and accessible
2. Check Redis connection in application logs
3. Monitor cache hit rate in metrics

### WebSocket Connection Failed

If WebSocket connections fail:
1. Verify WebSocket endpoint is accessible
2. Check CORS configuration allows your origin
3. Ensure SockJS fallback is enabled
4. Check firewall allows WebSocket connections

## Best Practices

1. **Always validate coordinates** before calling Mapbox API
2. **Use route caching** for frequently requested routes
3. **Handle errors gracefully** with fallback strategies
4. **Monitor API usage** to stay within rate limits
5. **Batch operations** when possible to reduce API calls
6. **Use WebSocket** for real-time updates instead of polling
7. **Set appropriate TTL** for cached routes based on traffic patterns
8. **Log API failures** for debugging and monitoring

## Rate Limits

Mapbox API has rate limits based on your plan:
- Free tier: 100,000 requests/month
- Pay-as-you-go: Higher limits

Monitor usage and implement rate limiting if needed.

## Next Steps

1. Integrate mapbox-common into your service
2. Configure Mapbox API key
3. Implement geocoding for address validation
4. Add route calculation for fare estimation
5. Set up WebSocket for real-time location tracking
6. Monitor API usage and cache performance

For questions or issues, refer to the main README.md or contact the platform team.
