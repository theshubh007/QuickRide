package com.quickride.kafka.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

/**
 * Base class for all ride-related events.
 * Uses Jackson polymorphic type handling for event type discrimination.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "eventType"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = RideCreatedEvent.class, name = "RIDE_CREATED"),
    @JsonSubTypes.Type(value = RideAssignedEvent.class, name = "RIDE_ASSIGNED"),
    @JsonSubTypes.Type(value = RideAcceptedEvent.class, name = "RIDE_ACCEPTED"),
    @JsonSubTypes.Type(value = RideStartedEvent.class, name = "RIDE_STARTED"),
    @JsonSubTypes.Type(value = RideCompletedEvent.class, name = "RIDE_COMPLETED"),
    @JsonSubTypes.Type(value = RideCancelledEvent.class, name = "RIDE_CANCELLED")
})
public abstract class RideEvent {

    @NotBlank(message = "Ride ID is required")
    private String rideId;

    @NotBlank(message = "Rider ID is required")
    private String riderId;

    @NotNull(message = "Timestamp is required")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant timestamp;

    /**
     * Returns the event type for routing and processing.
     */
    public abstract String getEventType();
}
