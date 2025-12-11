package com.quickride.matching.consumer;

import com.quickride.matching.event.RideCreatedEvent;
import com.quickride.matching.service.RideAssignmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RideEventConsumer {

    private final RideAssignmentService rideAssignmentService;

    @KafkaListener(topics = "ride.created", groupId = "matching-service-group")
    public void handleRideCreated(RideCreatedEvent event) {
        log.info("Received ride.created event for rideId: {}", event.getRideId());

        try {
            // Trigger driver matching and assignment
            rideAssignmentService.assignRideToDriver(
                    event.getRideId(),
                    event.getRiderId(),
                    event.getPickupLatitude(),
                    event.getPickupLongitude(),
                    event.getPickupAddress(),
                    event.getDropoffLatitude(),
                    event.getDropoffLongitude(),
                    event.getDropoffAddress(),
                    event.getEstimatedFare(),
                    null // vehicleType - could be added to event
            );

            log.info("Successfully processed ride.created event for rideId: {}", event.getRideId());

        } catch (Exception e) {
            log.error("Error processing ride.created event for rideId: {}", event.getRideId(), e);
            // In production, would implement retry logic or dead letter queue
        }
    }

    @KafkaListener(topics = "ride.reassignment.needed", groupId = "matching-service-group")
    public void handleReassignmentNeeded(com.quickride.matching.event.RideReassignmentNeededEvent event) {
        log.info("Received ride.reassignment.needed event for rideId: {}", event.getRideId());

        try {
            // Note: In production, would need to fetch ride details from ride service
            // For now, this is a placeholder showing the pattern
            log.info("Triggering reassignment for rideId: {} (attempt {})", 
                    event.getRideId(), event.getAttemptNumber());

            // Would call: rideAssignmentService.handleReassignment(...)
            // with ride details fetched from ride service

        } catch (Exception e) {
            log.error("Error processing reassignment for rideId: {}", event.getRideId(), e);
        }
    }
}
