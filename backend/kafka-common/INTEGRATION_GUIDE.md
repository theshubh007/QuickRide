# Kafka Common Integration Guide

This guide shows how to integrate the kafka-common module into your QuickRide microservice.

## Step 1: Add Dependency

Add the kafka-common dependency to your service's `pom.xml`:

```xml
<dependencies>
    <!-- Other dependencies -->
    
    <dependency>
        <groupId>com.quickride</groupId>
        <artifactId>kafka-common</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

## Step 2: Configure Kafka Properties

Add Kafka configuration to your `application.properties` or `application.yml`:

### application.properties
```properties
# Kafka Configuration
spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}

# Consumer Group (choose appropriate group from ConsumerGroups class)
spring.kafka.consumer.group-id=ride-service-group
```

### application.yml
```yaml
spring:
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    consumer:
      group-id: ride-service-group
```

## Step 3: Publishing Events

### Example: Ride Service Publishing Ride Created Event

```java
package com.quickride.ride.service;

import com.quickride.kafka.config.KafkaTopics;
import com.quickride.kafka.event.RideCreatedEvent;
import com.quickride.kafka.producer.EventProducer;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class RideService {

    private final EventProducer eventProducer;

    public RideService(EventProducer eventProducer) {
        this.eventProducer = eventProducer;
    }

    public Ride createRide(CreateRideRequest request) {
        // Create ride in database
        Ride ride = saveRide(request);

        // Publish ride created event
        RideCreatedEvent event = RideCreatedEvent.builder()
                .rideId(ride.getId())
                .riderId(ride.getRiderId())
                .pickup(new RideCreatedEvent.Location(
                        request.getPickupLat(),
                        request.getPickupLng(),
                        request.getPickupAddress()))
                .dropoff(new RideCreatedEvent.Location(
                        request.getDropoffLat(),
                        request.getDropoffLng(),
                        request.getDropoffAddress()))
                .vehicleType(request.getVehicleType())
                .estimatedFare(ride.getEstimatedFare())
                .timestamp(Instant.now())
                .build();

        // Async publish with ride ID as key for partitioning
        eventProducer.publishEvent(KafkaTopics.RIDE_EVENTS, ride.getId(), event);

        return ride;
    }

    private Ride saveRide(CreateRideRequest request) {
        // Database save logic
        return new Ride();
    }
}
```

## Step 4: Consuming Events

### Example: Matching Service Consuming Ride Events

```java
package com.quickride.matching.consumer;

import com.quickride.kafka.config.KafkaTopics;
import com.quickride.kafka.consumer.BaseEventConsumer;
import com.quickride.kafka.consumer.ConsumerGroups;
import com.quickride.kafka.event.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

@Service
public class RideEventConsumer extends BaseEventConsumer {

    private final DriverMatchingService matchingService;

    public RideEventConsumer(DriverMatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @KafkaListener(
            topics = KafkaTopics.RIDE_EVENTS,
            groupId = ConsumerGroups.MATCHING_SERVICE_GROUP,
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeRideEvent(
            @Payload RideEvent event,
            Acknowledgment acknowledgment) {
        processAndAcknowledge(event, acknowledgment);
    }

    @Override
    protected void processEvent(Object event) {
        if (event instanceof RideCreatedEvent rideCreated) {
            handleRideCreated(rideCreated);
        } else if (event instanceof RideCompletedEvent rideCompleted) {
            handleRideCompleted(rideCompleted);
        } else if (event instanceof RideCancelledEvent rideCancelled) {
            handleRideCancelled(rideCancelled);
        }
    }

    private void handleRideCreated(RideCreatedEvent event) {
        logger.info("Ride created: {}, starting driver matching", event.getRideId());
        matchingService.findAndAssignDriver(event);
    }

    private void handleRideCompleted(RideCompletedEvent event) {
        logger.info("Ride completed: {}, marking driver as available", event.getRideId());
        matchingService.markDriverAvailable(event.getDriverId());
    }

    private void handleRideCancelled(RideCancelledEvent event) {
        logger.info("Ride cancelled: {}, releasing driver", event.getRideId());
        if (event.getDriverId() != null) {
            matchingService.markDriverAvailable(event.getDriverId());
        }
    }
}
```

## Step 5: Publishing Location Updates

### Example: Driver Location Tracking

```java
package com.quickride.matching.service;

import com.quickride.kafka.config.KafkaTopics;
import com.quickride.kafka.event.LocationUpdateEvent;
import com.quickride.kafka.producer.EventProducer;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class LocationTrackingService {

    private final EventProducer eventProducer;

    public LocationTrackingService(EventProducer eventProducer) {
        this.eventProducer = eventProducer;
    }

    public void updateDriverLocation(String driverId, Double lat, Double lng, 
                                     Double heading, Double speed, String rideId) {
        LocationUpdateEvent event = LocationUpdateEvent.builder()
                .driverId(driverId)
                .lat(lat)
                .lng(lng)
                .heading(heading)
                .speed(speed)
                .rideId(rideId)
                .timestamp(Instant.now())
                .build();

        // Use driver ID as key for consistent partitioning
        eventProducer.publishEvent(KafkaTopics.LOCATION_UPDATES, driverId, event);
    }
}
```

## Step 6: Consuming Location Updates

### Example: Real-time Location Consumer

```java
package com.quickride.ride.consumer;

import com.quickride.kafka.config.KafkaTopics;
import com.quickride.kafka.consumer.BaseEventConsumer;
import com.quickride.kafka.consumer.ConsumerGroups;
import com.quickride.kafka.event.LocationUpdateEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

@Service
public class LocationUpdateConsumer extends BaseEventConsumer {

    private final WebSocketService webSocketService;
    private final RedisService redisService;

    public LocationUpdateConsumer(WebSocketService webSocketService, 
                                  RedisService redisService) {
        this.webSocketService = webSocketService;
        this.redisService = redisService;
    }

    @KafkaListener(
            topics = KafkaTopics.LOCATION_UPDATES,
            groupId = ConsumerGroups.RIDE_SERVICE_GROUP,
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeLocationUpdate(
            @Payload LocationUpdateEvent event,
            Acknowledgment acknowledgment) {
        processAndAcknowledge(event, acknowledgment);
    }

    @Override
    protected void processEvent(Object event) {
        if (event instanceof LocationUpdateEvent locationUpdate) {
            handleLocationUpdate(locationUpdate);
        }
    }

    private void handleLocationUpdate(LocationUpdateEvent event) {
        logger.debug("Location update for driver: {}", event.getDriverId());
        
        // Update Redis cache
        redisService.updateDriverLocation(
                event.getDriverId(), 
                event.getLat(), 
                event.getLng());
        
        // Push to rider via WebSocket if on active ride
        if (event.getRideId() != null) {
            webSocketService.pushLocationToRider(event.getRideId(), event);
        }
    }
}
```

## Step 7: Error Handling

The kafka-common module includes automatic error handling with exponential backoff retry. If you need custom error handling:

```java
@Service
public class CustomRideEventConsumer extends BaseEventConsumer {

    @Override
    protected void processEvent(Object event) {
        try {
            // Your processing logic
            if (event instanceof RideCreatedEvent rideCreated) {
                processRideCreated(rideCreated);
            }
        } catch (BusinessException e) {
            // Handle business logic errors
            logger.warn("Business error processing event: {}", e.getMessage());
            // Don't rethrow - acknowledge and skip
        } catch (Exception e) {
            // Handle technical errors
            logger.error("Technical error processing event", e);
            // Rethrow to trigger retry
            throw new RuntimeException("Failed to process event", e);
        }
    }
}
```

## Step 8: Testing with Embedded Kafka

```java
package com.quickride.ride.service;

import com.quickride.kafka.config.KafkaTopics;
import com.quickride.kafka.event.RideCreatedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DirtiesContext
@EmbeddedKafka(
    topics = {KafkaTopics.RIDE_EVENTS},
    partitions = 1
)
class RideServiceTest {

    @Autowired
    private RideService rideService;

    @Test
    void shouldPublishRideCreatedEvent() {
        // Given
        CreateRideRequest request = new CreateRideRequest();
        // Set request fields...

        // When
        Ride ride = rideService.createRide(request);

        // Then
        assertThat(ride).isNotNull();
        // Verify event was published (use Kafka test consumer)
    }
}
```

## Environment Variables

Set these environment variables for your service:

```bash
# Local Development
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# Docker Compose
export KAFKA_BOOTSTRAP_SERVERS=kafka:29092

# Kubernetes
export KAFKA_BOOTSTRAP_SERVERS=kafka-service.kafka.svc.cluster.local:9092

# AWS MSK
export KAFKA_BOOTSTRAP_SERVERS=b-1.quickride.xxxxx.kafka.us-east-1.amazonaws.com:9092
```

## Best Practices

1. **Use appropriate consumer groups**: Each service should have its own consumer group
2. **Key your messages**: Use meaningful keys (ride ID, driver ID) for consistent partitioning
3. **Handle idempotency**: Design consumers to handle duplicate messages
4. **Monitor lag**: Track consumer lag in production
5. **Set appropriate retention**: Balance storage costs with replay requirements
6. **Use async publishing**: Prefer async publishing for better throughput
7. **Validate events**: Use Bean Validation annotations on event classes
8. **Log correlation IDs**: Include trace IDs in events for distributed tracing
