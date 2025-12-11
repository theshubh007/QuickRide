package com.quickride.ride.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class FareEstimationService {

    private static final double BASE_FARE = 5.0;
    private static final double COST_PER_KM = 2.5;
    private static final double EARTH_RADIUS_KM = 6371.0;

    public Double calculateEstimatedFare(Double pickupLat, Double pickupLon, 
                                        Double dropoffLat, Double dropoffLon) {
        log.debug("Calculating estimated fare from ({}, {}) to ({}, {})", 
                pickupLat, pickupLon, dropoffLat, dropoffLon);

        // Calculate distance using Haversine formula
        double distance = calculateDistance(pickupLat, pickupLon, dropoffLat, dropoffLon);
        
        // Calculate fare: base fare + (distance * cost per km)
        double estimatedFare = BASE_FARE + (distance * COST_PER_KM);
        
        // Round to 2 decimal places
        estimatedFare = Math.round(estimatedFare * 100.0) / 100.0;
        
        log.debug("Estimated fare: ${} for distance: {} km", estimatedFare, distance);
        return estimatedFare;
    }

    private double calculateDistance(Double lat1, Double lon1, Double lat2, Double lon2) {
        // Haversine formula to calculate distance between two points on Earth
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon / 2) * Math.sin(dLon / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        double distance = EARTH_RADIUS_KM * c;
        
        // Round to 2 decimal places
        return Math.round(distance * 100.0) / 100.0;
    }
}
