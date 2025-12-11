# Kafka Common Module

Shared Kafka infrastructure and event schemas for the QuickRide platform.

## Overview

This module provides:
- **Kafka Topic Configuration**: Pre-configured topics for ride events, location updates, and notifications
- **Event Schemas**: JSON-based event models for all Kafka messages
- **Producer Base Classes**: Reusable Kafka producer with error handling and retry logic
- **Consumer Base Classes**: Reusable Kafka consumer with error handling and manual acknowledgment
- **Consumer Groups**: Centralized consumer group definitions for all microservices

## Topics

### ride-events
- **Purpose**: Ride lifecycle events (created, assigned, accepted, started, completed, cancelled)
- **Partitions**: 10
- **Retention**: 7 days
- **Event Types**: `RideCreatedEvent`, `RideAssignedEvent`, `RideAcceptedEvent`, `RideStartedEvent`, `RideCompletedEvent`, `RideCancelledEvent`

### location-updates
- **Purpose**: Real-time driver location tracking
- **Partitions**: 15
- **Retention**: 1 hour
- **Event Type**: `LocationUpdateEvent`

### notifications
- **Purpose**: User notifications (push, SMS, email)
- **Partitions**: 5
- **Retention**: 24 hours
- **Event Type**: `NotificationEvent`

## Usage

### Add Dependency

Add this module as a dependency in your service's `pom.xml`:

```xml
<dependency>
    <groupId>com.quickride</groupId>
    <artifactId>kafka-common</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Publishing Events

```java
@Service
public class RideEventPublisher {
    
    private final EventProducer eventProducer;
    
    public RideEventPublisher(EventProducer eventProducer) {
        this.eventProducer = eventProducer;
    }
    
    public void publishRideCreated(Ride ride) {
        RideCreatedEvent event = RideCreatedEvent.builder()
                .rideId(ride.getId())
                .riderId(ride.getRiderId())
                .pickup(new RideCreatedEvent.Location(
                    ride.getPickupLat(), 
                    ride.getPickupLng(), 
                    ride.getPickupAddress()))
                .dropoff(new RideCreatedEvent.Location(
                    ride.getDropoffLat(), 
                    ride.getDropoffLng(), 
                    ride.getDropoffAddress()))
                .estimatedFare(ride.getEstimatedFare())
                .timestamp(Instant.now())
                .build();
        
        eventProducer.publishEvent(KafkaTopics.RIDE_EVENTS, ride.getId(), event);
    }
}
```

### Consuming Events

```java
@Service
public class RideEventConsumer extends BaseEventConsumer {
    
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
            // Handle ride created event
            handleRideCreated(rideCreated);
        } else if (event instanceof RideCompletedEvent rideCompleted) {
            // Handle ride completed event
            handleRideCompleted(rideCompleted);
        }
    }
    
    private void handleRideCreated(RideCreatedEvent event) {
        logger.info("Processing ride created: {}", event.getRideId());
        // Your business logic here
    }
    
    private void handleRideCompleted(RideCompletedEvent event) {
        logger.info("Processing ride completed: {}", event.getRideId());
        // Your business logic here
    }
}
```

## Configuration

Add the following to your service's `application.properties`:

```properties
# Kafka Bootstrap Servers
spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}

# Consumer Group ID (use appropriate group from ConsumerGroups class)
spring.kafka.consumer.group-id=ride-service-group
```

## Error Handling

The module includes built-in error handling:

- **Producer**: Automatic retries (up to 5 times) with exponential backoff
- **Consumer**: Exponential backoff retry with configurable max attempts
- **Dead Letter Topics**: Failed messages can be routed to DLT for manual inspection

## Event Schemas

All events use JSON serialization with Jackson. Events include:

- **Validation**: Bean Validation annotations for required fields
- **Timestamps**: ISO-8601 formatted timestamps in UTC
- **Type Information**: Polymorphic type handling for ride events

## Consumer Groups

Predefined consumer groups ensure each service processes messages independently:

- `ride-service-group`: Ride Service
- `matching-service-group`: Matching Service
- `user-service-group`: User Service
- `notification-service-group`: Notification Service
- `analytics-service-group`: Analytics Service (future)

## Testing

The module includes test dependencies for embedded Kafka testing:

```java
@SpringBootTest
@EmbeddedKafka(topics = {KafkaTopics.RIDE_EVENTS})
public class EventProducerTest {
    // Your tests here
}
```
