package com.tomato.live.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.RiderLocation;

public interface RiderLocationRepository
        extends JpaRepository<RiderLocation, String> {

    List<RiderLocation> findByUpdatedAtAfter(LocalDateTime cutoffTime);

    List<RiderLocation> findAllByOrderByUpdatedAtDesc();
}