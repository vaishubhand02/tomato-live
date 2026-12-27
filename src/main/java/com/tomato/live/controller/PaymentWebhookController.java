package com.tomato.live.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.tomato.live.service.PaymentWebhookService;

@RestController
@RequestMapping("/api/payments")
public class PaymentWebhookController {

    private final PaymentWebhookService paymentWebhookService;

    public PaymentWebhookController(
            PaymentWebhookService paymentWebhookService) {
        this.paymentWebhookService = paymentWebhookService;
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> receiveWebhook(
            @RequestBody String rawBody,
            @RequestHeader("X-Signature") String signatureHeader) {

        paymentWebhookService.processSignedWebhook(
                rawBody, signatureHeader);

        return ResponseEntity.ok("Webhook processed successfully");
    }
}