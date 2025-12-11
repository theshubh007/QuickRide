package com.quickride.mapbox.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeocodingResult {
    private Coordinates coordinates;
    private String address;
    private String placeName;
    private String placeType;
}
