# Redis Common Integration Guide

This guide explains how to integrate the `redis-common` module into QuickRide microservices.

## Prerequisites

- Redis server running (via Docker Compose or standalone)
- Spring Boot 3.2.0 or higher
- Java 17 or higher

## Step 1: Add Dependency

Add the `redis-common` dependency to your service's `pom.xml`:

```xml
<dependencies>
    <!-- QuickRide Redis Common -->
    <dependency>
        <groupId>com.quickride</groupId>
        <artifactId>redis-common</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

## Step 2: Configure Component Scanning

Update your main application class to scan the Redis common package:

```java
package com.quickride.yourservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {
    "com.quickride.yourservice",
    "com.quickride.redis"  // Add this line
})
public class YourServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(YourServiceApplication.class, args);
    }
}
```

## Step 3: Add Redis Configuration

Add Redis configuration to your `application.yml`:

```yaml
spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      timeout: 3000
      lettuce:
        pool:
          max-active: 20
          max-idle: 10
          min-idle: 5
          max-wait: 2000
```

Or use environment variables in your Docker/Kubernetes deployment:

```bash
REDIS_HOST=quickride-redis
REDIS_PORT=6379
REDIS_PASSWORD=your-password
```

## Step 4: Inject and Use Repositories

### Example: Auth Service Integration

```java
package com.quickride.auth.service;

import com.quickride.redis.model.UserSession;
import com.quickride.redis.repository.UserSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {
    
    private final UserSessionRepository sessionRepository;
    
    public void createSession(String userId, String token, String role) {
        UserSession session = UserSession.builder()
            .userId(userId)
            .token(token)
            .role(role)
            .createdAt(LocalDateTime.now())
            .expiresAt(LocalDateTime.now().plusHours(24))
            .build();
        
        sessionRepository.saveSession(session);
    }
    
    public boolean validateToken(String token) {
        return sessionRepository.isSessionValid(token);
    }
    
    public void logout(String token) {
        sessionRepository.invalidateSession(token);
    }
}
```

### Example: Matching Service Integration

```java
package com.quickride.matching.service;

import com.quickride.redis.model.DriverLocation;
import com.quickride.redis.repository.DriverLocationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchingService {
    
    private final DriverLocationRepository driverLocationRepository;
    
    public void updateDriverLocation(String driverId, double lat, double lng) {
        DriverLocation location = DriverLocation.builder()
            .driverId(driverId)
            .latitude(lat)
            .longitude(lng)
            .status("AVAILABLE")
            .lastUpdated(LocalDateTime.now())
            .build();
        
        driverLocationRepository.saveDriverLocation(location);
    }
    
    public List<DriverLocation> findNearbyDrivers(double lat, double lng) {
        return driverLocationRepository.findNearbyDrivers(lat, lng, 5.0);
    }
}
```

### Example: Ride Service Integration

```java
package com.quickride.ride.service;

import com.quickride.redis.model.ActiveRide;
import com.quickride.redis.repository.ActiveRideRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RideService {
    
    private final ActiveRideRepository activeRideRepository;
    
    public void createRide(String rideId, String riderId, 
                          double pickupLat, double pickupLng,
                          double dropoffLat, double dropoffLng) {
        ActiveRide ride = ActiveRide.builder()
            .rideId(rideId)
            .riderId(riderId)
            .status("REQUESTED")
            .pickupLat(pickupLat)
            .pickupLng(pickupLng)
            .dropoffLat(dropoffLat)
            .dropoffLng(dropoffLng)
            .createdAt(LocalDateTime.now())
            .build();
        
        activeRideRepository.saveActiveRide(ride);
    }
    
    public void assignDriver(String rideId, String driverId) {
        ActiveRide ride = activeRideRepository.getActiveRide(rideId);
        if (ride != null) {
            ride.setDriverId(driverId);
            ride.setStatus("ASSIGNED");
            activeRideRepository.saveActiveRide(ride);
        }
    }
    
    public void completeRide(String rideId) {
        activeRideRepository.removeActiveRide(rideId);
    }
}
```

## Step 5: Testing

### Unit Testing with Embedded Redis

Add test dependency:

```xml
<dependency>
    <groupId>it.ozimov</groupId>
    <artifactId>embedded-redis</artifactId>
    <version>0.7.3</version>
    <scope>test</scope>
</dependency>
```

Create test configuration:

```java
@TestConfiguration
public class RedisTestConfig {
    
    private RedisServer redisServer;
    
    @PostConstruct
    public void startRedis() throws IOException {
        redisServer = new RedisServer(6370);
        redisServer.start();
    }
    
    @PreDestroy
    public void stopRedis() {
        if (redisServer != null) {
            redisServer.stop();
        }
    }
}
```

Write integration tests:

```java
@SpringBootTest
@Import(RedisTestConfig.class)
class DriverLocationRepositoryTest {
    
    @Autowired
    private DriverLocationRepository repository;
    
    @Test
    void testSaveAndRetrieveDriverLocation() {
        DriverLocation location = DriverLocation.builder()
            .driverId("test-driver")
            .latitude(37.7749)
            .longitude(-122.4194)
            .status("AVAILABLE")
            .build();
        
        repository.saveDriverLocation(location);
        
        DriverLocation retrieved = repository.getDriverLocation("test-driver");
        assertNotNull(retrieved);
        assertEquals("test-driver", retrieved.getDriverId());
    }
}
```

## Service-Specific Integration

### Auth Service
- Use `UserSessionRepository` for session management
- Use `UserSessionRepository` for token blacklisting
- Validate tokens on every protected endpoint

### Matching Service
- Use `DriverLocationRepository` for geospatial queries
- Update driver locations every 5 seconds
- Query nearby drivers within configurable radius

### Ride Service
- Use `ActiveRideRepository` for ride tracking
- Cache active rides for fast access
- Remove rides from cache when completed

### User Service
- Use `DriverLocationRepository` for driver status updates
- Update driver availability in real-time

## Performance Tuning

### Connection Pool Sizing

For services with high Redis usage (Matching Service, Ride Service):

```yaml
spring:
  data:
    redis:
      lettuce:
        pool:
          max-active: 50
          max-idle: 20
          min-idle: 10
```

For services with low Redis usage (Auth Service):

```yaml
spring:
  data:
    redis:
      lettuce:
        pool:
          max-active: 10
          max-idle: 5
          min-idle: 2
```

### Monitoring

Add actuator endpoints to monitor Redis:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

Enable Redis health check:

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

## Troubleshooting

### Connection Issues

If you see connection errors:

1. Verify Redis is running: `docker ps | grep redis`
2. Test connection: `redis-cli -h localhost -p 6379 ping`
3. Check network connectivity in Docker: `docker network inspect quickride-network`

### Serialization Issues

If you encounter serialization errors:

1. Ensure all model classes implement `Serializable`
2. Check Jackson configuration in `RedisConfig`
3. Verify Java Time module is registered

### Performance Issues

If Redis operations are slow:

1. Monitor connection pool utilization
2. Check Redis memory usage: `redis-cli info memory`
3. Review slow queries: `redis-cli slowlog get 10`
4. Consider increasing connection pool size

## Best Practices

1. **Always set TTL**: Prevent memory leaks by setting appropriate TTL values
2. **Use appropriate data structures**: GEO for locations, Sets for collections, Strings for simple values
3. **Batch operations**: Use pipelines for multiple operations
4. **Monitor cache hit rate**: Track effectiveness of caching strategy
5. **Handle failures gracefully**: Redis should enhance performance, not be a single point of failure
6. **Use connection pooling**: Never create new connections per operation
7. **Invalidate stale data**: Implement proper cache invalidation strategies

## Next Steps

1. Integrate redis-common into your service
2. Configure Redis connection settings
3. Implement caching for your use cases
4. Add monitoring and alerting
5. Test with production-like load

For questions or issues, refer to the main README.md or contact the platform team.
