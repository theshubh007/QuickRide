package com.quickride.mapbox.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationUpdate implements Serializable {
    private String driverId;
    private String rideId;
    private Coordinates coordinates;
    private LocalDateTime timestamp;
    private double speed; // in km/h
    private double heading; // in degrees
}
