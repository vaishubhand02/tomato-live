package com.tomato.live.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.tomato.live.dto.RiderOfferResponse;
import com.tomato.live.service.RiderOfferService;
import com.tomato.live.entity.RiderOffer;

@RestController
@RequestMapping("/api/riders")
public class RiderOfferController {

    private final RiderOfferService riderOfferService;

    public RiderOfferController(RiderOfferService riderOfferService) {
        this.riderOfferService = riderOfferService;
    }

    private void verifyRider(String id, Authentication authentication) {

        boolean isRider = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_RIDER"));

        if (!isRider || !id.equals(authentication.getName())) {
            throw new AccessDeniedException(
                    "You can access only your own rider offers");
        }
    }

    @GetMapping("/{id}/offers")
    public ResponseEntity<Map<String, List<RiderOfferResponse>>> getOffers(
            @PathVariable String id,
            Authentication authentication) {

        verifyRider(id, authentication);

        List<RiderOfferResponse> offers =
                riderOfferService.getOffers(id);

        return ResponseEntity.ok(Map.of("offers", offers));
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    public ResponseEntity<RiderOffer> acceptOffer(
            @PathVariable String id,
            @PathVariable String offerId,
            Authentication authentication) {

        verifyRider(id, authentication);

        RiderOffer offer = riderOfferService.acceptOffer(id, offerId);

        return ResponseEntity.ok(offer);
    }
}