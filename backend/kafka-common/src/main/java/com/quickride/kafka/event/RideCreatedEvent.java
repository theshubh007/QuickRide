package com.quickride.kafka.event;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Event published when a new ride request is created by a rider.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class RideCreatedEvent extends RideEvent {

    @NotNull(message = "Pickup location is required")
    private Location pickup;

    @NotNull(message = "Dropoff location is required")
    private Location dropoff;

    private String vehicleType;

    private Double estimatedFare;

    @Override
    public String getEventType() {
        return "RIDE_CREATED";
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Location {
        private Double lat;
        private Double lng;
        private String address;
    }
}
