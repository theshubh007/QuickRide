package com.quickride.matching.service;

import com.quickride.matching.dto.DriverInfo;
import com.quickride.matching.model.AssignmentStatus;
import com.quickride.matching.model.RideAssignment;
import com.quickride.matching.repository.RideAssignmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriverMatchingService {

    private final StringRedisTemplate redisTemplate;
    private final RideAssignmentRepository rideAssignmentRepository;

    @Value("${matching.search-radius-km:5.0}")
    private Double searchRadiusKm;

    private static final String DRIVER_LOCATION_KEY = "driver:locations";
    private static final String DRIVER_STATUS_KEY_PREFIX = "driver:status:";

    public Optional<DriverInfo> findBestDriver(String rideId, Double pickupLat, Double pickupLon, String vehicleType) {
        log.info("Finding best driver for rideId: {} at location ({}, {})", rideId, pickupLat, pickupLon);

        // Find nearby drivers using Redis GEORADIUS
        List<DriverInfo> nearbyDrivers = findNearbyDrivers(pickupLat, pickupLon);

        if (nearbyDrivers.isEmpty()) {
            log.warn("No drivers found within {}km radius", searchRadiusKm);
            return Optional.empty();
        }

        // Filter by availability and vehicle type
        List<DriverInfo> availableDrivers = filterAvailableDrivers(nearbyDrivers, vehicleType);

        if (availableDrivers.isEmpty()) {
            log.warn("No available drivers found matching criteria");
            return Optional.empty();
        }

        // Calculate scores and select best driver
        DriverInfo bestDriver = selectBestDriver(availableDrivers);

        log.info("Best driver found: {} with score: {}", bestDriver.getDriverId(), bestDriver.getScore());
        return Optional.of(bestDriver);
    }

    private List<DriverInfo> findNearbyDrivers(Double latitude, Double longitude) {
        Point center = new Point(longitude, latitude);
        Distance radius = new Distance(searchRadiusKm, RedisGeoCommands.DistanceUnit.KILOMETERS);
        Circle searchArea = new Circle(center, radius);

        GeoResults<RedisGeoCommands.GeoLocation<String>> results = redisTemplate.opsForGeo()
                .radius(DRIVER_LOCATION_KEY, searchArea);

        List<DriverInfo> drivers = new ArrayList<>();
        
        if (results != null) {
            results.forEach(result -> {
                String driverId = result.getContent().getName();
                Double distance = result.getDistance().getValue();
                Point point = result.getContent().getPoint();

                DriverInfo driver = DriverInfo.builder()
                        .driverId(driverId)
                        .latitude(point.getY())
                        .longitude(point.getX())
                        .distance(distance)
                        .build();

                drivers.add(driver);
            });
        }

        log.debug("Found {} drivers within {}km radius", drivers.size(), searchRadiusKm);
        return drivers;
    }

    private List<DriverInfo> filterAvailableDrivers(List<DriverInfo> drivers, String vehicleType) {
        List<DriverInfo> available = new ArrayList<>();

        for (DriverInfo driver : drivers) {
            String statusKey = DRIVER_STATUS_KEY_PREFIX + driver.getDriverId();
            String status = redisTemplate.opsForValue().get(statusKey);

            // Only include drivers with ONLINE status
            if ("ONLINE".equals(status)) {
                driver.setStatus(status);
                // For now, set default values - in production, fetch from driver service
                driver.setRating(4.5);
                driver.setAcceptanceRate(0.85);
                driver.setVehicleType(vehicleType != null ? vehicleType : "SEDAN");
                available.add(driver);
            }
        }

        log.debug("Filtered to {} available drivers", available.size());
        return available;
    }

    private DriverInfo selectBestDriver(List<DriverInfo> drivers) {
        // Calculate score for each driver: (1 / distance) * rating * acceptance_rate
        drivers.forEach(driver -> {
            double distanceScore = 1.0 / (driver.getDistance() + 0.1); // Add 0.1 to avoid division by zero
            double score = distanceScore * driver.getRating() * driver.getAcceptanceRate();
            driver.setScore(score);
        });

        // Sort by score descending and return the best
        return drivers.stream()
                .max(Comparator.comparing(DriverInfo::getScore))
                .orElseThrow(() -> new IllegalStateException("No drivers available"));
    }

    public RideAssignment createRideAssignment(String rideId, DriverInfo driver, Integer attemptNumber) {
        log.info("Creating ride assignment for rideId: {} with driverId: {}", rideId, driver.getDriverId());

        RideAssignment assignment = RideAssignment.builder()
                .rideId(rideId)
                .driverId(driver.getDriverId())
                .attemptNumber(attemptNumber)
                .status(AssignmentStatus.PENDING)
                .driverDistance(driver.getDistance())
                .driverScore(driver.getScore())
                .build();

        return rideAssignmentRepository.save(assignment);
    }
}
