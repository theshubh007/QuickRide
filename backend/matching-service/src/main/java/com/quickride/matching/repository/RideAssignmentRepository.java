package com.quickride.matching.repository;

import com.quickride.matching.model.AssignmentStatus;
import com.quickride.matching.model.RideAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RideAssignmentRepository extends JpaRepository<RideAssignment, String> {
    List<RideAssignment> findByRideIdOrderByAttemptNumberDesc(String rideId);
    Optional<RideAssignment> findByRideIdAndStatus(String rideId, AssignmentStatus status);
    List<RideAssignment> findByDriverIdAndStatus(String driverId, AssignmentStatus status);
}
