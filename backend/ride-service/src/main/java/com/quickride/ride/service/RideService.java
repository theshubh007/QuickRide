package com.quickride.ride.service;

import com.quickride.ride.dto.CreateRideRequest;
import com.quickride.ride.dto.RideResponse;
import com.quickride.ride.event.RideCreatedEvent;
import com.quickride.ride.exception.InvalidRequestException;
import com.quickride.ride.model.Ride;
import com.quickride.ride.model.RideStatus;
import com.quickride.ride.repository.RideRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class RideService {

    private final RideRepository rideRepository;
    private final KafkaProducerService kafkaProducerService;
    private final FareEstimationService fareEstimationService;

    private static final String RIDE_CREATED_TOPIC = "ride.created";

    @Transactional
    public RideResponse createRide(String riderId, CreateRideRequest request) {
        log.info("Creating ride request for riderId: {}", riderId);

        // Validate locations
        validateLocations(request);

        // Calculate estimated fare
        Double estimatedFare = fareEstimationService.calculateEstimatedFare(
                request.getPickupLatitude(),
                request.getPickupLongitude(),
                request.getDropoffLatitude(),
                request.getDropoffLongitude()
        );

        // Create ride entity
        Ride ride = Ride.builder()
                .riderId(riderId)
                .pickupLatitude(request.getPickupLatitude())
                .pickupLongitude(request.getPickupLongitude())
                .pickupAddress(request.getPickupAddress())
                .dropoffLatitude(request.getDropoffLatitude())
                .dropoffLongitude(request.getDropoffLongitude())
                .dropoffAddress(request.getDropoffAddress())
                .status(RideStatus.REQUESTED)
                .estimatedFare(estimatedFare)
                .build();

        Ride savedRide = rideRepository.save(ride);
        log.info("Ride created successfully with id: {}", savedRide.getId());

        // Publish ride created event to Kafka
        publishRideCreatedEvent(savedRide);

        return mapToRideResponse(savedRide);
    }

    private void validateLocations(CreateRideRequest request) {
        // Validate latitude range (-90 to 90)
        if (request.getPickupLatitude() < -90 || request.getPickupLatitude() > 90) {
            throw new InvalidRequestException("Invalid pickup latitude");
        }
        if (request.getDropoffLatitude() < -90 || request.getDropoffLatitude() > 90) {
            throw new InvalidRequestException("Invalid dropoff latitude");
        }

        // Validate longitude range (-180 to 180)
        if (request.getPickupLongitude() < -180 || request.getPickupLongitude() > 180) {
            throw new InvalidRequestException("Invalid pickup longitude");
        }
        if (request.getDropoffLongitude() < -180 || request.getDropoffLongitude() > 180) {
            throw new InvalidRequestException("Invalid dropoff longitude");
        }

        // Validate pickup and dropoff are not the same
        if (request.getPickupLatitude().equals(request.getDropoffLatitude()) &&
            request.getPickupLongitude().equals(request.getDropoffLongitude())) {
            throw new InvalidRequestException("Pickup and dropoff locations cannot be the same");
        }
    }

    private void publishRideCreatedEvent(Ride ride) {
        RideCreatedEvent event = RideCreatedEvent.builder()
                .rideId(ride.getId())
                .riderId(ride.getRiderId())
                .pickupLatitude(ride.getPickupLatitude())
                .pickupLongitude(ride.getPickupLongitude())
                .pickupAddress(ride.getPickupAddress())
                .dropoffLatitude(ride.getDropoffLatitude())
                .dropoffLongitude(ride.getDropoffLongitude())
                .dropoffAddress(ride.getDropoffAddress())
                .estimatedFare(ride.getEstimatedFare())
                .timestamp(LocalDateTime.now())
                .build();

        kafkaProducerService.sendEvent(RIDE_CREATED_TOPIC, ride.getId(), event);
    }

    private RideResponse mapToRideResponse(Ride ride) {
        return RideResponse.builder()
                .id(ride.getId())
                .riderId(ride.getRiderId())
                .driverId(ride.getDriverId())
                .pickupLatitude(ride.getPickupLatitude())
                .pickupLongitude(ride.getPickupLongitude())
                .pickupAddress(ride.getPickupAddress())
                .dropoffLatitude(ride.getDropoffLatitude())
                .dropoffLongitude(ride.getDropoffLongitude())
                .dropoffAddress(ride.getDropoffAddress())
                .status(ride.getStatus())
                .estimatedFare(ride.getEstimatedFare())
                .actualFare(ride.getActualFare())
                .distance(ride.getDistance())
                .duration(ride.getDuration())
                .requestedAt(ride.getRequestedAt())
                .assignedAt(ride.getAssignedAt())
                .acceptedAt(ride.getAcceptedAt())
                .startedAt(ride.getStartedAt())
                .completedAt(ride.getCompletedAt())
                .cancelledAt(ride.getCancelledAt())
                .createdAt(ride.getCreatedAt())
                .build();
    }
}


    @Transactional
    public RideResponse updateRideStatus(String rideId, UpdateRideStatusRequest request) {
        log.info("Updating ride status for rideId: {} to status: {}", rideId, request.getStatus());

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new com.quickride.ride.exception.ResourceNotFoundException(
                        "Ride not found with id: " + rideId));

        RideStatus oldStatus = ride.getStatus();
        RideStatus newStatus = request.getStatus();

        // Validate status transition
        validateStatusTransition(oldStatus, newStatus);

        // Update ride status and timestamps
        ride.setStatus(newStatus);
        updateRideTimestamps(ride, newStatus, request);

        Ride updatedRide = rideRepository.save(ride);
        log.info("Ride status updated successfully for rideId: {}", rideId);

        // Publish status change event
        publishStatusChangeEvent(updatedRide, oldStatus, newStatus);

        return mapToRideResponse(updatedRide);
    }

    private void validateStatusTransition(RideStatus oldStatus, RideStatus newStatus) {
        // Define valid transitions
        boolean isValidTransition = switch (oldStatus) {
            case REQUESTED -> newStatus == RideStatus.ASSIGNED || newStatus == RideStatus.CANCELLED;
            case ASSIGNED -> newStatus == RideStatus.ACCEPTED || newStatus == RideStatus.CANCELLED;
            case ACCEPTED -> newStatus == RideStatus.STARTED || newStatus == RideStatus.CANCELLED;
            case STARTED -> newStatus == RideStatus.COMPLETED || newStatus == RideStatus.CANCELLED;
            case COMPLETED, CANCELLED -> false; // Terminal states
        };

        if (!isValidTransition) {
            throw new InvalidRequestException(
                    String.format("Invalid status transition from %s to %s", oldStatus, newStatus));
        }
    }

    private void updateRideTimestamps(Ride ride, RideStatus newStatus, UpdateRideStatusRequest request) {
        LocalDateTime now = LocalDateTime.now();

        switch (newStatus) {
            case ASSIGNED -> {
                ride.setAssignedAt(now);
                if (request.getDriverId() != null) {
                    ride.setDriverId(request.getDriverId());
                }
            }
            case ACCEPTED -> ride.setAcceptedAt(now);
            case STARTED -> ride.setStartedAt(now);
            case COMPLETED -> {
                ride.setCompletedAt(now);
                if (request.getActualFare() != null) {
                    ride.setActualFare(request.getActualFare());
                }
                if (request.getDistance() != null) {
                    ride.setDistance(request.getDistance());
                }
                if (request.getDuration() != null) {
                    ride.setDuration(request.getDuration());
                }
            }
            case CANCELLED -> ride.setCancelledAt(now);
        }
    }

    private void publishStatusChangeEvent(Ride ride, RideStatus oldStatus, RideStatus newStatus) {
        com.quickride.ride.event.RideStatusChangedEvent event = 
                com.quickride.ride.event.RideStatusChangedEvent.builder()
                .rideId(ride.getId())
                .riderId(ride.getRiderId())
                .driverId(ride.getDriverId())
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .timestamp(LocalDateTime.now())
                .build();

        String topic = switch (newStatus) {
            case ASSIGNED -> "ride.assigned";
            case STARTED -> "ride.started";
            case COMPLETED -> "ride.completed";
            case CANCELLED -> "ride.cancelled";
            default -> "ride.status.changed";
        };

        kafkaProducerService.sendEvent(topic, ride.getId(), event);
    }


    public RideResponse getRideById(String rideId) {
        log.debug("Fetching ride details for rideId: {}", rideId);
        
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new com.quickride.ride.exception.ResourceNotFoundException(
                        "Ride not found with id: " + rideId));

        return mapToRideResponse(ride);
    }

    public com.quickride.ride.dto.RideHistoryResponse getRideHistory(
            String userId, 
            Integer page, 
            Integer size,
            String status,
            String startDate,
            String endDate) {
        log.debug("Fetching ride history for userId: {}", userId);

        org.springframework.data.domain.Pageable pageable = 
                org.springframework.data.domain.PageRequest.of(page, size);

        org.springframework.data.domain.Page<Ride> ridePage;

        if (status != null && !status.isEmpty()) {
            RideStatus rideStatus = RideStatus.valueOf(status.toUpperCase());
            ridePage = rideRepository.findByRiderIdAndStatusOrderByCreatedAtDesc(
                    userId, rideStatus, pageable);
        } else if (startDate != null && endDate != null) {
            LocalDateTime start = LocalDateTime.parse(startDate);
            LocalDateTime end = LocalDateTime.parse(endDate);
            ridePage = rideRepository.findByRiderIdAndCreatedAtBetweenOrderByCreatedAtDesc(
                    userId, start, end, pageable);
        } else {
            ridePage = rideRepository.findByRiderIdOrderByCreatedAtDesc(userId, pageable);
        }

        java.util.List<RideResponse> rides = ridePage.getContent().stream()
                .map(this::mapToRideResponse)
                .collect(java.util.stream.Collectors.toList());

        return com.quickride.ride.dto.RideHistoryResponse.builder()
                .rides(rides)
                .currentPage(ridePage.getNumber())
                .totalPages(ridePage.getTotalPages())
                .totalElements(ridePage.getTotalElements())
                .build();
    }

    public com.quickride.ride.dto.RideStatsResponse getRideStats(String userId) {
        log.debug("Fetching ride statistics for userId: {}", userId);

        java.util.List<Ride> allRides = rideRepository.findByRiderIdOrderByCreatedAtDesc(
                userId, org.springframework.data.domain.Pageable.unpaged()).getContent();

        long totalRides = allRides.size();
        long completedRides = allRides.stream()
                .filter(r -> r.getStatus() == RideStatus.COMPLETED)
                .count();
        long cancelledRides = allRides.stream()
                .filter(r -> r.getStatus() == RideStatus.CANCELLED)
                .count();

        double totalEarnings = allRides.stream()
                .filter(r -> r.getActualFare() != null)
                .mapToDouble(Ride::getActualFare)
                .sum();

        double totalDistance = allRides.stream()
                .filter(r -> r.getDistance() != null)
                .mapToDouble(Ride::getDistance)
                .sum();

        return com.quickride.ride.dto.RideStatsResponse.builder()
                .totalRides(totalRides)
                .completedRides(completedRides)
                .cancelledRides(cancelledRides)
                .totalEarnings(Math.round(totalEarnings * 100.0) / 100.0)
                .averageRating(0.0) // Placeholder - would need review data
                .totalDistance(Math.round(totalDistance * 100.0) / 100.0)
                .build();
    }


    @Transactional
    public RideResponse cancelRide(String rideId, String userId) {
        log.info("Cancelling ride for rideId: {} by userId: {}", rideId, userId);

        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new com.quickride.ride.exception.ResourceNotFoundException(
                        "Ride not found with id: " + rideId));

        // Verify user is authorized to cancel (rider or driver)
        if (!ride.getRiderId().equals(userId) && 
            (ride.getDriverId() == null || !ride.getDriverId().equals(userId))) {
            throw new InvalidRequestException("User not authorized to cancel this ride");
        }

        // Validate cancellation is allowed based on status
        if (ride.getStatus() == RideStatus.COMPLETED) {
            throw new InvalidRequestException("Cannot cancel a completed ride");
        }

        if (ride.getStatus() == RideStatus.CANCELLED) {
            throw new InvalidRequestException("Ride is already cancelled");
        }

        RideStatus oldStatus = ride.getStatus();
        ride.setStatus(RideStatus.CANCELLED);
        ride.setCancelledAt(LocalDateTime.now());

        Ride cancelledRide = rideRepository.save(ride);
        log.info("Ride cancelled successfully for rideId: {}", rideId);

        // Publish cancellation event
        publishStatusChangeEvent(cancelledRide, oldStatus, RideStatus.CANCELLED);

        return mapToRideResponse(cancelledRide);
    }
