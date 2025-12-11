package com.quickride.kafka.event;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Event published when a driver accepts an assigned ride.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class RideAcceptedEvent extends RideEvent {

    @NotBlank(message = "Driver ID is required")
    private String driverId;

    @Override
    public String getEventType() {
        return "RIDE_ACCEPTED";
    }
}
