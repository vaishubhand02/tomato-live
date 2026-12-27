package com.tomato.live.service;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

import com.tomato.live.entity.RiderLocation;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.User;
import com.tomato.live.entity.UserRole;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.PaymentStatus;
import com.tomato.live.entity.RiderOffer;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.UserRepository;

@Component
public class DispatchWorker {

    private final DispatchQueue dispatchQueue;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final RiderLocationService riderLocationService;
    private final RiderOfferService riderOfferService;

    public DispatchWorker(
            DispatchQueue dispatchQueue,
            OrderRepository orderRepository,
            UserRepository userRepository,
            RiderLocationService riderLocationService,
            RiderOfferService riderOfferService) {

        this.dispatchQueue = dispatchQueue;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.riderLocationService = riderLocationService;
        this.riderOfferService = riderOfferService;
    }

    private void processDispatch(String orderId) {

        Order order = orderRepository.findById(orderId).orElse(null);

        if (order == null
                || order.getPaymentStatus() != PaymentStatus.PAID
                || order.getStatus() != OrderStatus.READY
                || order.getRiderId() != null) {
            return;
        }

        User restaurant = userRepository
                .findByIdAndRole(order.getRestaurantId(), UserRole.RESTAURANT)
                .orElse(null);

        if (restaurant == null
                || restaurant.getLatitude() == null
                || restaurant.getLongitude() == null) {
            System.out.println("Restaurant location missing: " + orderId);
            return;
        }

        List<RiderLocation> onlineRiders =
                riderLocationService.getOnlineRiders();

        List<RiderLocation> sortedRiders = onlineRiders.stream()
                .sorted(Comparator.comparingDouble(rider ->
                        riderLocationService.calculateDistance(
                                restaurant.getLatitude(),
                                restaurant.getLongitude(),
                                rider.getLatitude(),
                                rider.getLongitude())))
                .toList();

        List<OrderStatus> activeStatuses = List.of(
                OrderStatus.ACCEPTED,
                OrderStatus.READY,
                OrderStatus.PICKED_UP
        );

        for (RiderLocation rider : sortedRiders) {

            long activeOrders = orderRepository.countByRiderIdAndStatusIn(
                    rider.getRiderId(), activeStatuses);

            if (activeOrders >= 2) {
                continue;
            }

            boolean offerLimitReached =
                    riderOfferService.hasReachedOfferLimit(
                            orderId, rider.getRiderId());

            if (offerLimitReached) {
                continue;
            }

            double distance = riderLocationService.calculateDistance(
                    restaurant.getLatitude(),
                    restaurant.getLongitude(),
                    rider.getLatitude(),
                    rider.getLongitude());

            RiderOffer offer = riderOfferService.createOffer(
                    rider.getRiderId(), orderId);

            System.out.println(
                    "Offer created for rider: " + rider.getRiderId()
                    + ", distance: " + distance
                    + " km, offer ID: " + offer.getId());

            dispatchQueue.addOrderWithDelay(orderId, 30);
            return;
        }

        System.out.println("No eligible rider available for order: " + orderId
                + ". Retrying dispatch after 15 seconds.");

        dispatchQueue.addOrderWithDelay(orderId, 15);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startWorker() {
    	List<Order> pendingOrders =
    	        orderRepository.findByStatusAndPaymentStatus(
    	                OrderStatus.READY,
    	                PaymentStatus.PAID
    	        );

    	for (Order order : pendingOrders) {
    	    if (order.getRiderId() == null) {
    	        dispatchQueue.addOrder(order.getId());

    	        System.out.println(
    	                "Recovered pending order into dispatch queue: "
    	                + order.getId()
    	        );
    	    }
    	}

        Thread workerThread = new Thread(() -> {

            while (!Thread.currentThread().isInterrupted()) {
                try {
                    String orderId = dispatchQueue.getNextOrder();

                    System.out.println(
                            "Dispatch processing for order: " + orderId);

                    RiderOffer pendingOffer = riderOfferService
                            .getPendingOfferForOrder(orderId);

                    if (pendingOffer != null
                            && pendingOffer.getExpiresAt().isAfter(
                                    java.time.LocalDateTime.now())) {
                        continue;
                    }

                    riderOfferService.expirePendingOffers(orderId);
                    processDispatch(orderId);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    System.err.println(
                            "Dispatch worker error: " + e.getMessage());
                }
            }

        });

        workerThread.setName("dispatch-worker");
        workerThread.setDaemon(true);
        workerThread.start();
    }
}