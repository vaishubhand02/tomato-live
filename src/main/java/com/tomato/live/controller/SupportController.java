package com.tomato.live.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.*;

import com.tomato.live.entity.Order;
import com.tomato.live.entity.OrderStatus;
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
        String question = request.getOrDefault("question", "").toLowerCase();

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("order_id is required");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        Map<String, Object> response = new HashMap<>();

        response.put("order_id", order.getId());
        response.put("status", order.getStatus().name());
        response.put("payment_status", order.getPaymentStatus().name());

        if (order.getRiderId() != null) {
            response.put("rider_id", order.getRiderId());
        }

        String answer;
        String delayReason = "No verified delay information available.";

        switch (order.getStatus()) {

            case DELIVERED:
                answer = "Your order has been successfully delivered.";
                break;

            case CANCELLED:
                answer = "Your order has been cancelled.";
                break;

            case PICKED_UP:
                answer = "Your rider has picked up your order. It is on the way.";
                break;

            case READY:
                answer = "Your food is ready. Rider dispatch is in progress.";
                break;

            case ACCEPTED:
                answer = "The restaurant has accepted your order.";
                break;

            default:
                answer = "Your order is currently " + order.getStatus().name() + ".";
        }

        if (question.contains("late") || question.contains("delay")) {
            answer += " We are checking the order progress.";
            response.put("delay_reason", delayReason);
        }

        else if (question.contains("where") || question.contains("track")) {
            answer += " You can follow your order using live tracking.";
        }

        else {
            response.put("delay_reason", delayReason);
        }

        response.put("answer", answer);
        response.put("support_type",
                question.contains("late") || question.contains("delay")
                        ? "DELAY_INQUIRY" : "ORDER_TRACKING");

        return response;
    }
}