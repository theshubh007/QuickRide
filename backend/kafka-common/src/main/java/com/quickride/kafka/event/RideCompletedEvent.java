package com.quickride.kafka.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Event published when a ride is completed.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class RideCompletedEvent extends RideEvent {

    @NotBlank(message = "Driver ID is required")
    private String driverId;

    @NotNull(message = "Final fare is required")
    private Double finalFare;

    @NotNull(message = "Distance is required")
    private Double distanceKm;

    @NotNull(message = "Duration is required")
    private Integer durationMinutes;

    @Override
    public String getEventType() {
        return "RIDE_COMPLETED";
    }
}
