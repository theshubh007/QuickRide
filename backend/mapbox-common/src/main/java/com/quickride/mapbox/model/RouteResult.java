package com.quickride.mapbox.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RouteResult {
    private double distance; // in meters
    private double duration; // in seconds
    private List<Coordinates> geometry;
    private List<RouteStep> steps;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RouteStep {
        private String instruction;
        private double distance;
        private double duration;
        private String maneuver;
    }
}
