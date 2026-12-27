package com.tomato.live.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.PaymentEvent;

public interface PaymentEventRepository
        extends JpaRepository<PaymentEvent, String> {

    Optional<PaymentEvent> findByEventId(String eventId);

    boolean existsByEventId(String eventId);
}