package com.quickride.kafka.event;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Event published when a driver is assigned to a ride request.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class RideAssignedEvent extends RideEvent {

    @NotBlank(message = "Driver ID is required")
    private String driverId;

    private String driverName;

    private String vehicleType;

    private String licensePlate;

    private Double driverRating;

    private Integer estimatedArrivalMinutes;

    @Override
    public String getEventType() {
        return "RIDE_ASSIGNED";
    }
}
