package com.tomato.live.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.tomato.live.dto.CreateOrderRequest;
import com.tomato.live.entity.Order;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.PaymentStatus;
import com.tomato.live.repository.UserRepository;
import com.tomato.live.entity.User;
import com.tomato.live.entity.UserRole;
import org.springframework.security.access.AccessDeniedException;


@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final DispatchQueue dispatchQueue;
    private final UserRepository userRepository;

    public OrderService(
            OrderRepository orderRepository,
            DispatchQueue dispatchQueue,
            UserRepository userRepository) {

        this.orderRepository = orderRepository;
        this.dispatchQueue = dispatchQueue;
        this.userRepository = userRepository;
    }
    public Order createOrder(
            CreateOrderRequest request,
            String idempotencyKey,
            String customerId) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key is required");
        }

        return orderRepository.findByIdempotencyKey(idempotencyKey)
                .orElseGet(() -> {
                    Order order = new Order();

                    order.setCustomerId(customerId);
                    order.setRestaurantId(request.getRestaurantId());
                    order.setTotal(request.getTotal());
                    order.setStatus(OrderStatus.PLACED);
                    order.setCreatedAt(LocalDateTime.now());
                    order.setIdempotencyKey(idempotencyKey);

                    return orderRepository.save(order);
                });
    }
    public Order getOrderById(String id) {
        return orderRepository.findById(id)
                .orElseThrow(() ->
                    new RuntimeException("Order not found"));
    }
    public Order getOrderByIdForUser(String id, String userId, UserRole role) {

        Order order = getOrderById(id);

        if (role == UserRole.ADMIN) {
            return order;
        }

        User user = userRepository.findByIdAndRole(userId, role)
                .orElseThrow(() ->
                        new AccessDeniedException("User role verification failed"));

        boolean hasAccess = switch (role) {
            case CUSTOMER -> order.getCustomerId().equals(user.getId());
            case RESTAURANT -> order.getRestaurantId().equals(user.getId());
            case RIDER -> order.getRiderId() != null
                    && order.getRiderId().equals(user.getId());
            case ADMIN -> true;
        };

        if (!hasAccess) {
            throw new AccessDeniedException("You are not allowed to access this order");
        }

        return order;
    }
    
    public Order updateOrderStatus(
            String id,
            OrderStatus newStatus,
            String userId,
            UserRole role) {

        Order order = getOrderById(id);

        // Verify order ownership
        if (role != UserRole.ADMIN) {
            getOrderByIdForUser(id, userId, role);
        }

        OrderStatus currentStatus = order.getStatus();
        
        // Role-based permission
        boolean permitted = switch (role) {
            case CUSTOMER ->
                newStatus == OrderStatus.CANCELLED
                && currentStatus == OrderStatus.PLACED;

            case RESTAURANT ->
                (currentStatus == OrderStatus.PLACED
                        && newStatus == OrderStatus.ACCEPTED)
                || (currentStatus == OrderStatus.ACCEPTED
                        && newStatus == OrderStatus.READY);

            case RIDER ->
                (currentStatus == OrderStatus.READY
                        && newStatus == OrderStatus.PICKED_UP)
                || (currentStatus == OrderStatus.PICKED_UP
                        && newStatus == OrderStatus.DELIVERED);

            case ADMIN -> true;
        };

        if (!permitted) {
            throw new AccessDeniedException(
                    "You are not allowed to perform this status update");
        }

        if (newStatus == OrderStatus.ACCEPTED
                && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new IllegalStateException(
                    "Order cannot be accepted before successful payment");
        }

        boolean validTransition = switch (currentStatus) {
            case PLACED ->
                newStatus == OrderStatus.ACCEPTED
                || newStatus == OrderStatus.CANCELLED;

            case ACCEPTED ->
                newStatus == OrderStatus.READY
                || newStatus == OrderStatus.CANCELLED;

            case READY -> newStatus == OrderStatus.PICKED_UP;

            case PICKED_UP -> newStatus == OrderStatus.DELIVERED;

            case DELIVERED, CANCELLED -> false;
        };

        if (!validTransition) {
            throw new IllegalStateException(
                    "Invalid order status transition: "
                    + currentStatus + " to " + newStatus);
        }

        order.setStatus(newStatus);

        Order savedOrder = orderRepository.save(order);

        if (newStatus == OrderStatus.READY
                && savedOrder.getPaymentStatus() == PaymentStatus.PAID) {

            dispatchQueue.addOrder(savedOrder.getId());

            System.out.println(
                    "Ready order added to dispatch queue: "
                    + savedOrder.getId());
        }

        return savedOrder;
    }
}