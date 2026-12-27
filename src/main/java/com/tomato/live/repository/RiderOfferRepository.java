package com.tomato.live.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import com.tomato.live.entity.RiderOffer;

public interface RiderOfferRepository
        extends JpaRepository<RiderOffer, String> {

    List<RiderOffer> findByRiderIdAndStatus(
            String riderId, String status);

    List<RiderOffer> findByOrderIdAndStatus(
            String orderId, String status);
    boolean existsByOrderIdAndRiderIdAndStatus(
            String orderId,
            String riderId,
            String status);
    List<RiderOffer> findByRiderIdAndStatusAndExpiresAtAfter(
            String riderId,
            String status,
            LocalDateTime currentTime);
    List<RiderOffer> findByOrderIdAndStatusAndExpiresAtBefore(
            String orderId,
            String status,
            LocalDateTime currentTime);
    boolean existsByOrderIdAndRiderIdAndStatusAndExpiresAtAfter(
            String orderId,
            String riderId,
            String status,
            LocalDateTime currentTime);
    boolean existsByOrderIdAndRiderId(String orderId, String riderId);
    long countByOrderIdAndRiderId(String orderId, String riderId);
}