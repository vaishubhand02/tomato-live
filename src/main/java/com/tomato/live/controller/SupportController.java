package com.tomato.live.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.tomato.live.entity.Order;
import com.tomato.live.repository.OrderRepository;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final OrderRepository orderRepository;

    public SupportController(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @PostMapping("/ask")
    public Map<String, Object> ask(@RequestBody Map<String, String> request) {

        String orderId = request.get("order_id");

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("order_id is required");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        Map<String, Object> response = new HashMap<>();

        response.put("order_id", order.getId());
        response.put("status", order.getStatus().name());

        if (order.getRiderId() != null) {
            response.put("rider_id", order.getRiderId());
        }

        String answer;

        switch (order.getStatus().name()) {
            case "DELIVERED":
                answer = "Your order has been delivered.";
                break;
            case "CANCELLED":
                answer = "Your order has been cancelled.";
                break;
            case "READY":
                answer = "Your order is ready and waiting for rider assignment.";
                break;
            case "PICKED_UP":
                answer = "Your rider has picked up the order. It is on the way.";
                break;
            default:
                answer = "Your order is currently " + order.getStatus().name() + ".";
        }

        response.put("answer", answer);
        response.put("delay_reason", "No verified delay information available.");

        return response;
    }
}