package com.quickride.mapbox.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Coordinates implements Serializable {
    private double latitude;
    private double longitude;
    
    public static Coordinates of(double latitude, double longitude) {
        return Coordinates.builder()
                .latitude(latitude)
                .longitude(longitude)
                .build();
    }
}
