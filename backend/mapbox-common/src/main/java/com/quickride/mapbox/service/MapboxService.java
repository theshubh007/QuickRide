package com.quickride.mapbox.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.quickride.mapbox.config.MapboxConfig;
import com.quickride.mapbox.exception.GeocodingException;
import com.quickride.mapbox.exception.RouteCalculationException;
import com.quickride.mapbox.model.Coordinates;
import com.quickride.mapbox.model.GeocodingResult;
import com.quickride.mapbox.model.RouteResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MapboxService {
    
    private final MapboxConfig mapboxConfig;
    private final RestTemplate mapboxRestTemplate;
    
    /**
     * Convert address to coordinates (geocoding)
     * Requirements: 5.1, 5.4
     */
    public GeocodingResult geocode(String address) {
        if (address == null || address.trim().isEmpty()) {
            throw new GeocodingException("Address cannot be null or empty");
        }
        
        int attempts = 0;
        Exception lastException = null;
        
        while (attempts < mapboxConfig.getRetry().getMaxAttempts()) {
            try {
                String encodedAddress = URLEncoder.encode(address, StandardCharsets.UTF_8);
                String url = UriComponentsBuilder
                        .fromHttpUrl(mapboxConfig.getGeocodingUrl())
                        .path("/" + encodedAddress + ".json")
                        .queryParam("access_token", mapboxConfig.getKey())
                        .queryParam("limit", 1)
                        .toUriString();
                
                log.debug("Geocoding address: {} (attempt {})", address, attempts + 1);
                
                JsonNode response = mapboxRestTemplate.getForObject(url, JsonNode.class);
                
                if (response == null || !response.has("features") || response.get("features").isEmpty()) {
                    throw new GeocodingException("No results found for address: " + address);
                }
                
                JsonNode feature = response.get("features").get(0);
                JsonNode coordinates = feature.get("geometry").get("coordinates");
                
                double longitude = coordinates.get(0).asDouble();
                double latitude = coordinates.get(1).asDouble();
                String placeName = feature.get("place_name").asText();
                String placeType = feature.has("place_type") && feature.get("place_type").size() > 0
                        ? feature.get("place_type").get(0).asText()
                        : "unknown";
                
                log.info("Successfully geocoded address: {} to coordinates: [{}, {}]", address, latitude, longitude);
                
                return GeocodingResult.builder()
                        .coordinates(Coordinates.of(latitude, longitude))
                        .address(address)
                        .placeName(placeName)
                        .placeType(placeType)
                        .build();
                
            } catch (RestClientException e) {
                lastException = e;
                attempts++;
                log.warn("Geocoding attempt {} failed for address: {}", attempts, address, e);
                
                if (attempts < mapboxConfig.getRetry().getMaxAttempts()) {
                    try {
                        Thread.sleep(mapboxConfig.getRetry().getDelay());
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new GeocodingException("Geocoding interrupted", ie);
                    }
                }
            } catch (Exception e) {
                throw new GeocodingException("Failed to geocode address: " + address, e);
            }
        }
        
        throw new GeocodingException("Failed to geocode address after " + attempts + " attempts: " + address, lastException);
    }
    
    /**
     * Convert coordinates to address (reverse geocoding)
     * Requirements: 5.1, 5.4
     */
    public GeocodingResult reverseGeocode(double latitude, double longitude) {
        validateCoordinates(latitude, longitude);
        
        int attempts = 0;
        Exception lastException = null;
        
        while (attempts < mapboxConfig.getRetry().getMaxAttempts()) {
            try {
                String url = UriComponentsBuilder
                        .fromHttpUrl(mapboxConfig.getGeocodingUrl())
                        .path("/" + longitude + "," + latitude + ".json")
                        .queryParam("access_token", mapboxConfig.getKey())
                        .queryParam("limit", 1)
                        .toUriString();
                
                log.debug("Reverse geocoding coordinates: [{}, {}] (attempt {})", latitude, longitude, attempts + 1);
                
                JsonNode response = mapboxRestTemplate.getForObject(url, JsonNode.class);
                
                if (response == null || !response.has("features") || response.get("features").isEmpty()) {
                    throw new GeocodingException("No results found for coordinates: [" + latitude + ", " + longitude + "]");
                }
                
                JsonNode feature = response.get("features").get(0);
                String placeName = feature.get("place_name").asText();
                String placeType = feature.has("place_type") && feature.get("place_type").size() > 0
                        ? feature.get("place_type").get(0).asText()
                        : "unknown";
                
                log.info("Successfully reverse geocoded coordinates: [{}, {}] to address: {}", latitude, longitude, placeName);
                
                return GeocodingResult.builder()
                        .coordinates(Coordinates.of(latitude, longitude))
                        .address(placeName)
                        .placeName(placeName)
                        .placeType(placeType)
                        .build();
                
            } catch (RestClientException e) {
                lastException = e;
                attempts++;
                log.warn("Reverse geocoding attempt {} failed for coordinates: [{}, {}]", attempts, latitude, longitude, e);
                
                if (attempts < mapboxConfig.getRetry().getMaxAttempts()) {
                    try {
                        Thread.sleep(mapboxConfig.getRetry().getDelay());
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new GeocodingException("Reverse geocoding interrupted", ie);
                    }
                }
            } catch (Exception e) {
                throw new GeocodingException("Failed to reverse geocode coordinates: [" + latitude + ", " + longitude + "]", e);
            }
        }
        
        throw new GeocodingException("Failed to reverse geocode after " + attempts + " attempts: [" + latitude + ", " + longitude + "]", lastException);
    }
    
    /**
     * Calculate route between pickup and dropoff locations
     * Requirements: 5.3
     */
    public RouteResult calculateRoute(Coordinates pickup, Coordinates dropoff) {
        validateCoordinates(pickup.getLatitude(), pickup.getLongitude());
        validateCoordinates(dropoff.getLatitude(), dropoff.getLongitude());
        
        int attempts = 0;
        Exception lastException = null;
        
        while (attempts < mapboxConfig.getRetry().getMaxAttempts()) {
            try {
                String coordinates = String.format("%f,%f;%f,%f",
                        pickup.getLongitude(), pickup.getLatitude(),
                        dropoff.getLongitude(), dropoff.getLatitude());
                
                String url = UriComponentsBuilder
                        .fromHttpUrl(mapboxConfig.getDirectionsUrl())
                        .path("/" + coordinates)
                        .queryParam("access_token", mapboxConfig.getKey())
                        .queryParam("geometries", "geojson")
                        .queryParam("steps", "true")
                        .queryParam("overview", "full")
                        .toUriString();
                
                log.debug("Calculating route from [{}, {}] to [{}, {}] (attempt {})",
                        pickup.getLatitude(), pickup.getLongitude(),
                        dropoff.getLatitude(), dropoff.getLongitude(),
                        attempts + 1);
                
                JsonNode response = mapboxRestTemplate.getForObject(url, JsonNode.class);
                
                if (response == null || !response.has("routes") || response.get("routes").isEmpty()) {
                    throw new RouteCalculationException("No route found between the specified locations");
                }
                
                JsonNode route = response.get("routes").get(0);
                double distance = route.get("distance").asDouble(); // meters
                double duration = route.get("duration").asDouble(); // seconds
                
                // Parse geometry
                List<Coordinates> geometry = new ArrayList<>();
                JsonNode geometryNode = route.get("geometry").get("coordinates");
                for (JsonNode coord : geometryNode) {
                    double lng = coord.get(0).asDouble();
                    double lat = coord.get(1).asDouble();
                    geometry.add(Coordinates.of(lat, lng));
                }
                
                // Parse steps for turn-by-turn directions
                List<RouteResult.RouteStep> steps = new ArrayList<>();
                if (route.has("legs")) {
                    JsonNode legs = route.get("legs");
                    for (JsonNode leg : legs) {
                        if (leg.has("steps")) {
                            for (JsonNode step : leg.get("steps")) {
                                String instruction = step.has("maneuver") && step.get("maneuver").has("instruction")
                                        ? step.get("maneuver").get("instruction").asText()
                                        : "";
                                double stepDistance = step.get("distance").asDouble();
                                double stepDuration = step.get("duration").asDouble();
                                String maneuver = step.has("maneuver") && step.get("maneuver").has("type")
                                        ? step.get("maneuver").get("type").asText()
                                        : "";
                                
                                steps.add(RouteResult.RouteStep.builder()
                                        .instruction(instruction)
                                        .distance(stepDistance)
                                        .duration(stepDuration)
                                        .maneuver(maneuver)
                                        .build());
                            }
                        }
                    }
                }
                
                log.info("Successfully calculated route: distance={}m, duration={}s, steps={}",
                        distance, duration, steps.size());
                
                return RouteResult.builder()
                        .distance(distance)
                        .duration(duration)
                        .geometry(geometry)
                        .steps(steps)
                        .build();
                
            } catch (RestClientException e) {
                lastException = e;
                attempts++;
                log.warn("Route calculation attempt {} failed", attempts, e);
                
                if (attempts < mapboxConfig.getRetry().getMaxAttempts()) {
                    try {
                        Thread.sleep(mapboxConfig.getRetry().getDelay());
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RouteCalculationException("Route calculation interrupted", ie);
                    }
                }
            } catch (Exception e) {
                throw new RouteCalculationException("Failed to calculate route", e);
            }
        }
        
        throw new RouteCalculationException("Failed to calculate route after " + attempts + " attempts", lastException);
    }
    
    /**
     * Calculate estimated time of arrival (ETA) in seconds
     * Requirements: 5.3
     */
    public double calculateETA(Coordinates pickup, Coordinates dropoff) {
        RouteResult route = calculateRoute(pickup, dropoff);
        return route.getDuration();
    }
    
    /**
     * Validate coordinates are within valid ranges
     */
    private void validateCoordinates(double latitude, double longitude) {
        if (latitude < -90 || latitude > 90) {
            throw new GeocodingException("Invalid latitude: " + latitude + ". Must be between -90 and 90");
        }
        if (longitude < -180 || longitude > 180) {
            throw new GeocodingException("Invalid longitude: " + longitude + ". Must be between -180 and 180");
        }
    }
}
