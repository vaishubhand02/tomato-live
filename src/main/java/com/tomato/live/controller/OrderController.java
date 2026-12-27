package com.tomato.live.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.tomato.live.dto.CreateOrderRequest;
import com.tomato.live.dto.UpdateOrderStatusRequest;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.RiderLocation;
import com.tomato.live.repository.RiderLocationRepository;
import com.tomato.live.service.OrderService;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final RiderLocationRepository riderLocationRepository;

    public OrderController(
            OrderService orderService,
            RiderLocationRepository riderLocationRepository) {

        this.orderService = orderService;
        this.riderLocationRepository = riderLocationRepository;
    }
    // Create Order
 // Create Order
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication authentication) {

        String customerId = authentication.getName();

        return orderService.createOrder(
                request,
                idempotencyKey,
                customerId
        );
    }

    // Get Order
 // Get Order
    @GetMapping("/{id}")
    public Order getOrder(
            @PathVariable String id,
            Authentication authentication) {

        String userId = authentication.getName();
        String role = authentication.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("User role not found"))
                .replace("ROLE_", "");

        return orderService.getOrderByIdForUser(
                id,
                userId,
                com.tomato.live.entity.UserRole.valueOf(role)
        );
    }

    // Update Order Status
    @PostMapping("/{id}/status")
    public Order updateOrderStatus(
            @PathVariable String id,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            Authentication authentication) {

        String userId = authentication.getName();

        String role = authentication.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("User role not found"))
                .replace("ROLE_", "");
        return orderService.updateOrderStatus(
                id,
                request.getStatus(),
                userId,
                com.tomato.live.entity.UserRole.valueOf(role)
        );
    }
    @GetMapping("/{id}/track")
    public Map<String, Object> trackOrder(
            @PathVariable String id,
            Authentication authentication) {

        String userId = authentication.getName();

        String role = authentication.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("User role not found"))
                .replace("ROLE_", "");
        Order order = orderService.getOrderByIdForUser(
                id,
                userId,
                com.tomato.live.entity.UserRole.valueOf(role)
        );

        Map<String, Object> response = new HashMap<>();

        response.put("orderId", order.getId());
        response.put("status", order.getStatus());

        if (order.getRiderId() != null) {
            RiderLocation location = riderLocationRepository
                    .findById(order.getRiderId())
                    .orElse(null);

            if (location != null) {
                response.put("riderId", location.getRiderId());
                response.put("latitude", location.getLatitude());
                response.put("longitude", location.getLongitude());
                response.put("updatedAt", location.getUpdatedAt());
            }
        }

        return response;
    }
    
}