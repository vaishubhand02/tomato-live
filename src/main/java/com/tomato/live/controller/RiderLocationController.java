package com.tomato.live.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.tomato.live.dto.RiderLocationRequest;
import com.tomato.live.entity.RiderLocation;
import com.tomato.live.entity.UserRole;
import com.tomato.live.service.RiderLocationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/riders")
public class RiderLocationController {

    private final RiderLocationService riderLocationService;

    public RiderLocationController(RiderLocationService riderLocationService) {
        this.riderLocationService = riderLocationService;
    }

    @PostMapping("/{id}/location")
    public ResponseEntity<RiderLocation> updateLocation(
            @PathVariable String id,
            @Valid @RequestBody RiderLocationRequest request,
            Authentication authentication) {

        String userId = authentication.getName();

        boolean isRider = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_RIDER"));

        if (!isRider || !id.equals(userId)) {
            throw new AccessDeniedException(
                    "Riders can update only their own location");
        }

        RiderLocation location =
                riderLocationService.updateLocation(id, request);

        return ResponseEntity.ok(location);
    }

    @GetMapping("/online")
    public ResponseEntity<?> getOnlineRiders() {
        return ResponseEntity.ok(
                riderLocationService.getOnlineRiders()
        );
    }
}