package com.quickride.kafka.event;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Event published when a ride is cancelled by rider or driver.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class RideCancelledEvent extends RideEvent {

    @NotBlank(message = "Cancelled by is required")
    private String cancelledBy; // "RIDER" or "DRIVER"

    private String driverId;

    private String reason;

    @Override
    public String getEventType() {
        return "RIDE_CANCELLED";
    }
}
