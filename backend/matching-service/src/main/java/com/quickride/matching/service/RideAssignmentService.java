package com.quickride.matching.service;

import com.quickride.matching.dto.DriverInfo;
import com.quickride.matching.event.RideAssignedEvent;
import com.quickride.matching.model.AssignmentStatus;
import com.quickride.matching.model.RideAssignment;
import com.quickride.matching.repository.RideAssignmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RideAssignmentService {

    private final RideAssignmentRepository rideAssignmentRepository;
    private final DriverMatchingService driverMatchingService;
    private final KafkaProducerService kafkaProducerService;

    @Value("${matching.driver-timeout-seconds:60}")
    private Integer driverTimeoutSeconds;

    @Value("${matching.max-retry-attempts:3}")
    private Integer maxRetryAttempts;

    private static final String RIDE_ASSIGNED_TOPIC = "ride.assigned";

    @Transactional
    public RideAssignment assignRideToDriver(String rideId, String riderId, 
                                            Double pickupLat, Double pickupLon,
                                            String pickupAddress,
                                            Double dropoffLat, Double dropoffLon,
                                            String dropoffAddress,
                                            Double estimatedFare,
                                            String vehicleType) {
        log.info("Assigning ride {} to a driver", rideId);

        // Get current attempt number
        List<RideAssignment> previousAssignments = rideAssignmentRepository
                .findByRideIdOrderByAttemptNumberDesc(rideId);
        Integer attemptNumber = previousAssignments.isEmpty() ? 1 : 
                previousAssignments.get(0).getAttemptNumber() + 1;

        if (attemptNumber > maxRetryAttempts) {
            log.error("Max retry attempts ({}) exceeded for rideId: {}", maxRetryAttempts, rideId);
            throw new IllegalStateException("Unable to find available driver after " + maxRetryAttempts + " attempts");
        }

        // Find best available driver
        Optional<DriverInfo> bestDriver = driverMatchingService.findBestDriver(
                rideId, pickupLat, pickupLon, vehicleType);

        if (bestDriver.isEmpty()) {
            log.warn("No available drivers found for rideId: {}", rideId);
            throw new IllegalStateException("No available drivers found");
        }

        // Create ride assignment
        RideAssignment assignment = driverMatchingService.createRideAssignment(
                rideId, bestDriver.get(), attemptNumber);

        // Publish ride assigned event
        publishRideAssignedEvent(rideId, riderId, bestDriver.get(), 
                pickupLat, pickupLon, pickupAddress,
                dropoffLat, dropoffLon, dropoffAddress, estimatedFare);

        log.info("Ride {} assigned to driver {} (attempt {})", 
                rideId, bestDriver.get().getDriverId(), attemptNumber);

        return assignment;
    }

    private void publishRideAssignedEvent(String rideId, String riderId, DriverInfo driver,
                                         Double pickupLat, Double pickupLon, String pickupAddress,
                                         Double dropoffLat, Double dropoffLon, String dropoffAddress,
                                         Double estimatedFare) {
        RideAssignedEvent event = RideAssignedEvent.builder()
                .rideId(rideId)
                .riderId(riderId)
                .driverId(driver.getDriverId())
                .driverName("Driver " + driver.getDriverId()) // Placeholder
                .driverLatitude(driver.getLatitude())
                .driverLongitude(driver.getLongitude())
                .driverDistance(driver.getDistance())
                .pickupLatitude(pickupLat)
                .pickupLongitude(pickupLon)
                .pickupAddress(pickupAddress)
                .dropoffLatitude(dropoffLat)
                .dropoffLongitude(dropoffLon)
                .dropoffAddress(dropoffAddress)
                .estimatedFare(estimatedFare)
                .timestamp(LocalDateTime.now())
                .build();

        kafkaProducerService.sendEvent(RIDE_ASSIGNED_TOPIC, rideId, event);
    }

    @Scheduled(fixedDelay = 10000) // Run every 10 seconds
    @Transactional
    public void checkExpiredAssignments() {
        log.debug("Checking for expired ride assignments");

        List<RideAssignment> pendingAssignments = rideAssignmentRepository
                .findByDriverIdAndStatus(null, AssignmentStatus.PENDING);

        LocalDateTime now = LocalDateTime.now();

        for (RideAssignment assignment : pendingAssignments) {
            LocalDateTime expiryTime = assignment.getAssignedAt().plusSeconds(driverTimeoutSeconds);

            if (now.isAfter(expiryTime)) {
                log.warn("Assignment {} expired for rideId: {}", 
                        assignment.getId(), assignment.getRideId());

                assignment.setStatus(AssignmentStatus.EXPIRED);
                assignment.setExpiredAt(now);
                rideAssignmentRepository.save(assignment);

                // Trigger reassignment (would be handled by Kafka consumer in production)
                log.info("Triggering reassignment for rideId: {}", assignment.getRideId());
            }
        }
    }
}


    @Transactional
    public void handleDriverResponse(String rideId, String driverId, Boolean accepted) {
        log.info("Driver {} response for rideId {}: {}", driverId, rideId, accepted ? "ACCEPTED" : "REJECTED");

        // Find pending assignment
        Optional<RideAssignment> assignmentOpt = rideAssignmentRepository
                .findByRideIdAndStatus(rideId, AssignmentStatus.PENDING);

        if (assignmentOpt.isEmpty()) {
            log.warn("No pending assignment found for rideId: {}", rideId);
            throw new IllegalStateException("No pending assignment found");
        }

        RideAssignment assignment = assignmentOpt.get();

        if (!assignment.getDriverId().equals(driverId)) {
            log.error("Driver {} not assigned to ride {}", driverId, rideId);
            throw new IllegalStateException("Driver not assigned to this ride");
        }

        if (accepted) {
            // Driver accepted
            assignment.setStatus(AssignmentStatus.ACCEPTED);
            assignment.setRespondedAt(LocalDateTime.now());
            rideAssignmentRepository.save(assignment);

            log.info("Driver {} accepted ride {}", driverId, rideId);

            // Publish acceptance event (would update ride status to ACCEPTED)
            kafkaProducerService.sendEvent("ride.accepted", rideId, 
                    new com.quickride.matching.event.RideAcceptedEvent(rideId, driverId, LocalDateTime.now()));

        } else {
            // Driver rejected
            assignment.setStatus(AssignmentStatus.REJECTED);
            assignment.setRespondedAt(LocalDateTime.now());
            rideAssignmentRepository.save(assignment);

            log.info("Driver {} rejected ride {}, triggering reassignment", driverId, rideId);

            // Trigger reassignment (would be handled by Kafka consumer in production)
            // For now, just log - in production this would publish an event
            kafkaProducerService.sendEvent("ride.reassignment.needed", rideId,
                    new com.quickride.matching.event.RideReassignmentNeededEvent(rideId, 
                            assignment.getAttemptNumber(), LocalDateTime.now()));
        }
    }

    @Transactional
    public void handleReassignment(String rideId, String riderId,
                                   Double pickupLat, Double pickupLon, String pickupAddress,
                                   Double dropoffLat, Double dropoffLon, String dropoffAddress,
                                   Double estimatedFare, String vehicleType) {
        log.info("Handling reassignment for rideId: {}", rideId);

        try {
            assignRideToDriver(rideId, riderId, pickupLat, pickupLon, pickupAddress,
                    dropoffLat, dropoffLon, dropoffAddress, estimatedFare, vehicleType);
        } catch (IllegalStateException e) {
            log.error("Reassignment failed for rideId: {}", rideId, e);
            // Publish failure event
            kafkaProducerService.sendEvent("ride.matching.failed", rideId,
                    new com.quickride.matching.event.RideMatchingFailedEvent(rideId, 
                            e.getMessage(), LocalDateTime.now()));
        }
    }
}
