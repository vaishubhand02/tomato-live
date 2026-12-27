package com.tomato.live.service;

import java.util.List;
import java.util.UUID;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.tomato.live.entity.RiderOffer;
import com.tomato.live.repository.RiderOfferRepository;
import com.tomato.live.dto.RiderOfferResponse;
import org.springframework.transaction.annotation.Transactional;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.entity.Order;
import com.tomato.live.repository.UserRepository;
import com.tomato.live.entity.User;
import com.tomato.live.entity.UserRole;
import org.springframework.security.access.AccessDeniedException;
@Service
public class RiderOfferService {

    private final RiderOfferRepository riderOfferRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public RiderOfferService(
            RiderOfferRepository riderOfferRepository,
            OrderRepository orderRepository,
            UserRepository userRepository) {

        this.riderOfferRepository = riderOfferRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    public RiderOffer createOffer(String riderId, String orderId) {

        RiderOffer offer = new RiderOffer();

        offer.setId(UUID.randomUUID().toString());
        offer.setRiderId(riderId);
        offer.setOrderId(orderId);
        offer.setStatus("PENDING");
        offer.setCreatedAt(LocalDateTime.now());
        offer.setExpiresAt(LocalDateTime.now().plusSeconds(30));
        return riderOfferRepository.save(offer);
    }
    public void expirePendingOffers(String orderId) {

        List<RiderOffer> expiredOffers =
                riderOfferRepository.findByOrderIdAndStatusAndExpiresAtBefore(
                        orderId,
                        "PENDING",
                        LocalDateTime.now()
                );

        for (RiderOffer offer : expiredOffers) {
            offer.setStatus("EXPIRED");
            riderOfferRepository.save(offer);
        }
    }

    public List<RiderOfferResponse> getOffers(String riderId) {

        List<RiderOffer> pendingOffers =
                riderOfferRepository.findByRiderIdAndStatusAndExpiresAtAfter(
                        riderId,
                        "PENDING",
                        LocalDateTime.now()
                );

        LocalDateTime now = LocalDateTime.now();

        return pendingOffers.stream()
                .filter(offer -> offer.getExpiresAt().isAfter(now))
                .map(offer -> new RiderOfferResponse(
                        offer.getId(),
                        offer.getOrderId()
                ))
                .toList();
    }
    public boolean hasPendingOffer(String orderId, String riderId) {
        return riderOfferRepository
                .existsByOrderIdAndRiderIdAndStatusAndExpiresAtAfter(
                        orderId,
                        riderId,
                        "PENDING",
                        LocalDateTime.now()
                );
    }
    public boolean hasAlreadyReceivedOffer(String orderId, String riderId) {
        return riderOfferRepository
                .existsByOrderIdAndRiderId(orderId, riderId);
    }
    public boolean hasReachedOfferLimit(String orderId, String riderId) {
        long offerCount = riderOfferRepository
                .countByOrderIdAndRiderId(orderId, riderId);

        return offerCount >= 5;
    }
    public RiderOffer getPendingOfferForOrder(String orderId) {

        List<RiderOffer> offers =
                riderOfferRepository.findByOrderIdAndStatus(
                        orderId, "PENDING");

        return offers.stream()
                .filter(offer ->
                        offer.getExpiresAt().isAfter(LocalDateTime.now()))
                .findFirst()
                .orElse(null);
    }
    @Transactional
    public RiderOffer acceptOffer(String riderId, String offerId) {

        // Lock and verify rider
        User rider = userRepository.findByIdWithLock(riderId)
                .orElseThrow(() ->
                        new AccessDeniedException("Rider not found"));

        if (rider.getRole() != UserRole.RIDER) {
            throw new AccessDeniedException("User is not a rider");
        }

        RiderOffer offer = riderOfferRepository.findById(offerId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Offer not found"));

        if (!riderId.equals(offer.getRiderId())) {
            throw new AccessDeniedException(
                    "This offer does not belong to this rider");
        }

        if (!"PENDING".equals(offer.getStatus())) {
            throw new IllegalStateException("Offer is not pending");
        }

        if (!offer.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new IllegalStateException("Offer has expired");
        }

        Order order = orderRepository.findByIdWithLock(offer.getOrderId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        if (order.getStatus() != com.tomato.live.entity.OrderStatus.READY) {
            throw new IllegalStateException(
                    "Order is not ready for rider assignment");
        }
        if (order.getRiderId() != null) {
            throw new IllegalStateException(
                    "Order is already assigned to another rider");
        }

        List<com.tomato.live.entity.OrderStatus> activeStatuses = List.of(
                com.tomato.live.entity.OrderStatus.ACCEPTED,
                com.tomato.live.entity.OrderStatus.READY,
                com.tomato.live.entity.OrderStatus.PICKED_UP
        );

        long activeOrderCount = orderRepository.countByRiderIdAndStatusIn(
                riderId, activeStatuses);

        if (activeOrderCount >= 2) {
            throw new IllegalStateException(
                    "Rider has reached maximum order capacity");
        }

        order.setRiderId(riderId);
        orderRepository.save(order);

        offer.setStatus("ACCEPTED");

        return riderOfferRepository.save(offer);
    }
}
