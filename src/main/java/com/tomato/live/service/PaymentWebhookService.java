package com.tomato.live.service;

import org.springframework.stereotype.Service;

import com.tomato.live.dto.PaymentWebhookRequest;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.PaymentEvent;
import com.tomato.live.entity.PaymentStatus;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.PaymentEventRepository;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentWebhookService {

    private final OrderRepository orderRepository;
    private final PaymentEventRepository paymentEventRepository;
    private final DispatchQueue dispatchQueue;

    public PaymentWebhookService(
            OrderRepository orderRepository,
            PaymentEventRepository paymentEventRepository,
            DispatchQueue dispatchQueue) {

        this.orderRepository = orderRepository;
        this.paymentEventRepository = paymentEventRepository;
        this.dispatchQueue = dispatchQueue;
    }
    private boolean verifySignature(String rawBody, String signatureHeader) {

        try {
            if (signatureHeader == null || rawBody == null) {
                return false;
            }

            String[] parts = signatureHeader.split(",");

            if (parts.length != 2
                    || !parts[0].startsWith("t=")
                    || !parts[1].startsWith("v1=")) {
                return false;
            }

            String timestamp = parts[0].substring(2);
            String receivedSignature = parts[1].substring(3);

            long webhookTime = Long.parseLong(timestamp);
            long currentTime = java.time.Instant.now().getEpochSecond();

            if (Math.abs(currentTime - webhookTime) > 300) {
                return false;
            }

            String payload = timestamp + "." + rawBody;

            javax.crypto.Mac mac =
                    javax.crypto.Mac.getInstance("HmacSHA256");

            javax.crypto.spec.SecretKeySpec secretKey =
                    new javax.crypto.spec.SecretKeySpec(
                            "whsec_aiopen_r2_test".getBytes(
                                    java.nio.charset.StandardCharsets.UTF_8),
                            "HmacSHA256"
                    );

            mac.init(secretKey);

            byte[] calculatedHash = mac.doFinal(
                    payload.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );

            String calculatedSignature =
                    java.util.HexFormat.of().formatHex(calculatedHash);

            return java.security.MessageDigest.isEqual(
                    calculatedSignature.getBytes(
                            java.nio.charset.StandardCharsets.UTF_8),
                    receivedSignature.getBytes(
                            java.nio.charset.StandardCharsets.UTF_8)
            );

        } catch (Exception e) {
            return false;
        }
    }
    
    public void processSignedWebhook(String rawBody, String signatureHeader) {

        if (!verifySignature(rawBody, signatureHeader)) {
            throw new IllegalArgumentException(
                    "Invalid payment webhook signature");
        }

        try {
            tools.jackson.databind.ObjectMapper mapper =
                    new tools.jackson.databind.ObjectMapper();

            PaymentWebhookRequest request =
                    mapper.readValue(rawBody, PaymentWebhookRequest.class);

            processPayment(request);

        } catch (tools.jackson.core.JacksonException e) {
            throw new IllegalArgumentException(
                    "Invalid webhook JSON payload");
        }
    }
    
    public void processPayment(PaymentWebhookRequest request) {

        if (paymentEventRepository.existsByEventId(request.getEvent_id())) {
            return;
        }

        Order order = orderRepository.findById(request.getOrder_id())
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        PaymentEvent event = new PaymentEvent();
        event.setEventId(request.getEvent_id());
        event.setOrderId(request.getOrder_id());
        event.setPaymentStatus(request.getStatus());
        event.setReceivedAt(java.time.LocalDateTime.now());

        paymentEventRepository.save(event);

        if ("SUCCESS".equalsIgnoreCase(request.getStatus())) {
            order.setPaymentStatus(PaymentStatus.PAID);
        } else if ("FAILED".equalsIgnoreCase(request.getStatus())) {
            order.setPaymentStatus(PaymentStatus.FAILED);
        } else {
            throw new IllegalArgumentException("Invalid payment status");
        }

        orderRepository.save(order);
        
    }
}