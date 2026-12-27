package com.tomato.live.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.tomato.live.entity.RiderOffer;
import com.tomato.live.service.RiderOfferService;

@RestController
@RequestMapping("/api/dispatch")
public class DispatchController {

    private final RiderOfferService riderOfferService;

    public DispatchController(RiderOfferService riderOfferService) {
        this.riderOfferService = riderOfferService;
    }

    @PostMapping("/offers")
    public ResponseEntity<RiderOffer> createOffer(
            @RequestParam String riderId,
            @RequestParam String orderId) {

        RiderOffer offer =
                riderOfferService.createOffer(riderId, orderId);

        return ResponseEntity.ok(offer);
    }
}