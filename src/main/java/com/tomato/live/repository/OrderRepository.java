package com.tomato.live.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.tomato.live.entity.Order;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, String> {

    Optional<Order> findByIdempotencyKey(String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdWithLock(@Param("id") String id);
    List<Order> findByRiderIdAndStatusIn(
            String riderId,
            List<com.tomato.live.entity.OrderStatus> statuses
    );
    long countByRiderIdAndStatusIn(
            String riderId,
            List<com.tomato.live.entity.OrderStatus> statuses
    );
    List<Order> findByStatusAndPaymentStatus(
            com.tomato.live.entity.OrderStatus status,
            com.tomato.live.entity.PaymentStatus paymentStatus
    );
}