# QuickRide Redis Common Module

Shared Redis infrastructure and repository classes for the QuickRide platform.

## Overview

This module provides:
- Redis connection configuration with connection pooling
- Repository classes for driver locations (geospatial), user sessions, and active rides
- TTL policies for different data types
- Cache invalidation strategies

## Features

### 1. Driver Location Repository
- **Geospatial indexing** using Redis GEO commands
- **Proximity-based queries** for finding nearby drivers
- **Automatic TTL** of 30 minutes for driver locations
- **Status management** (AVAILABLE, BUSY, OFFLINE)

### 2. User Session Repository
- **JWT token validation** and session management
- **Token blacklisting** for logout functionality
- **Automatic expiration** based on token expiry time
- **Multi-session support** per user

### 3. Active Ride Repository
- **Fast access** to active ride data
- **Indexed by rider and driver** for quick lookups
- **Automatic TTL** of 24 hours
- **Status tracking** throughout ride lifecycle

### 4. Cache Invalidation Service
- **Pattern-based invalidation** for bulk operations
- **Targeted invalidation** by user, driver, or ride
- **Cache statistics** for monitoring

## Configuration

Add the following properties to your `application.yml`:

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: # optional
      timeout: 3000
      pool:
        max-active: 20
        max-idle: 10
        min-idle: 5
        max-wait: 2000
```

## Usage

### 1. Add Dependency

Add to your service's `pom.xml`:

```xml
<dependency>
    <groupId>com.quickride</groupId>
    <artifactId>redis-common</artifactId>
    <version>1.0.0</version>
</dependency>
```

### 2. Enable Component Scanning

Add to your Spring Boot application:

```java
@SpringBootApplication
@ComponentScan(basePackages = {"com.quickride.yourservice", "com.quickride.redis"})
public class YourServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(YourServiceApplication.class, args);
    }
}
```

### 3. Inject Repositories

```java
@Service
@RequiredArgsConstructor
public class YourService {
    
    private final DriverLocationRepository driverLocationRepository;
    private final UserSessionRepository userSessionRepository;
    private final ActiveRideRepository activeRideRepository;
    
    // Use the repositories...
}
```

## Examples

### Driver Location Management

```java
// Save driver location
DriverLocation location = DriverLocation.builder()
    .driverId("driver123")
    .latitude(37.7749)
    .longitude(-122.4194)
    .status("AVAILABLE")
    .vehicleType("SEDAN")
    .rating(4.8)
    .acceptanceRate(0.95)
    .lastUpdated(LocalDateTime.now())
    .build();

driverLocationRepository.saveDriverLocation(location);

// Find nearby drivers within 5km
List<DriverLocation> nearbyDrivers = 
    driverLocationRepository.findNearbyDrivers(37.7749, -122.4194, 5.0);

// Update driver status
driverLocationRepository.updateDriverStatus("driver123", "BUSY");
```

### User Session Management

```java
// Save session
UserSession session = UserSession.builder()
    .userId("user123")
    .email("user@example.com")
    .role("RIDER")
    .token("jwt-token-here")
    .createdAt(LocalDateTime.now())
    .expiresAt(LocalDateTime.now().plusHours(24))
    .build();

userSessionRepository.saveSession(session);

// Validate session
boolean isValid = userSessionRepository.isSessionValid("jwt-token-here");

// Invalidate session (logout)
userSessionRepository.invalidateSession("jwt-token-here");
```

### Active Ride Management

```java
// Save active ride
ActiveRide ride = ActiveRide.builder()
    .rideId("ride123")
    .riderId("rider123")
    .driverId("driver123")
    .status("STARTED")
    .pickupLat(37.7749)
    .pickupLng(-122.4194)
    .dropoffLat(37.7849)
    .dropoffLng(-122.4094)
    .estimatedFare(25.50)
    .createdAt(LocalDateTime.now())
    .build();

activeRideRepository.saveActiveRide(ride);

// Get active ride for rider
ActiveRide riderRide = activeRideRepository.getActiveRideByRider("rider123");

// Update ride status
activeRideRepository.updateRideStatus("ride123", "COMPLETED");

// Remove completed ride
activeRideRepository.removeActiveRide("ride123");
```

### Cache Invalidation

```java
// Invalidate specific user cache
cacheInvalidationService.invalidateUserCache("user123");

// Invalidate all driver locations
cacheInvalidationService.invalidateAllDriverLocations();

// Get cache statistics
CacheStats stats = cacheInvalidationService.getCacheStats();
```

## TTL Policies

| Data Type | TTL | Reason |
|-----------|-----|--------|
| Driver Location | 30 minutes | Drivers update location every 5 seconds; 30 min allows for temporary disconnections |
| User Session | Based on JWT expiry | Matches token lifetime (typically 24 hours) |
| Active Ride | 24 hours | Rides typically complete within hours; 24h provides buffer for edge cases |
| Token Blacklist | 48 hours | Longer than session TTL to prevent token reuse |

## Performance Considerations

### Connection Pooling
- **Max Active**: 20 connections
- **Max Idle**: 10 connections
- **Min Idle**: 5 connections
- **Max Wait**: 2 seconds

These settings provide a balance between resource usage and performance for typical workloads.

### Geospatial Queries
- Redis GEO commands use sorted sets internally
- O(N+log(M)) complexity where N is nearby items and M is total items
- Efficient for radius queries up to ~10km with thousands of drivers

### Cache Hit Rate
Expected cache hit rates:
- **Driver locations**: 90%+ (frequently updated and queried)
- **User sessions**: 95%+ (validated on every request)
- **Active rides**: 85%+ (accessed throughout ride lifecycle)

## Monitoring

Monitor these Redis metrics:
- **Connection pool utilization**: Should stay below 80%
- **Memory usage**: Monitor for memory leaks
- **Cache hit rate**: Track via application metrics
- **Command latency**: Should be <10ms for most operations

## Testing

The module includes unit tests for all repository classes. Run tests with:

```bash
mvn test
```

## Integration with Services

This module is used by:
- **Auth Service**: User session management
- **Matching Service**: Driver location queries
- **Ride Service**: Active ride tracking
- **User Service**: Driver status management

## Requirements Addressed

- **Requirement 4.2**: Cache layer for 35-40% faster query times
- **Requirement 4.5**: Configurable TTL for different data types
- **Requirement 7.1**: Driver status updates in cache within 1 second
