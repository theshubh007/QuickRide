package com.quickride.ride.repository;

import com.quickride.ride.model.Ride;
import com.quickride.ride.model.RideStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RideRepository extends JpaRepository<Ride, String> {
    Page<Ride> findByRiderIdOrderByCreatedAtDesc(String riderId, Pageable pageable);
    Page<Ride> findByDriverIdOrderByCreatedAtDesc(String driverId, Pageable pageable);
    Page<Ride> findByRiderIdAndStatusOrderByCreatedAtDesc(String riderId, RideStatus status, Pageable pageable);
    Page<Ride> findByRiderIdAndCreatedAtBetweenOrderByCreatedAtDesc(String riderId, LocalDateTime start, LocalDateTime end, Pageable pageable);
    List<Ride> findByRiderIdAndStatus(String riderId, RideStatus status);
}
