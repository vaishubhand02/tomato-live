package com.tomato.live.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.tomato.live.entity.User;
import com.tomato.live.entity.UserRole;
import com.tomato.live.repository.UserRepository;
import com.tomato.live.security.JwtService;

import jakarta.transaction.Transactional;

@RestController
@RequestMapping("/api/eval")
public class EvalController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${app.eval.enabled:false}")
    private boolean evalEnabled;

    public EvalController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/actors")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> createActors(
            @RequestBody Map<String, Object> request) {

        if (!evalEnabled) {
            throw new IllegalStateException("Evaluation endpoint is disabled");
        }

        int riders = ((Number) request.get("riders")).intValue();
        int restaurants = ((Number) request.get("restaurants")).intValue();
        int customers = ((Number) request.get("customers")).intValue();

        Map<String, Object> near =
                (Map<String, Object>) request.get("near");

        double latitude = ((Number) near.get("lat")).doubleValue();
        double longitude = ((Number) near.get("lng")).doubleValue();

        int capacity =
                ((Number) request.get("rider_capacity")).intValue();

        if (riders < 0 || restaurants < 0 || customers < 0
                || capacity <= 0) {
            throw new IllegalArgumentException("Invalid actor count or capacity");
        }

        Map<String, Object> response = new HashMap<>();

        response.put("riders",
                createUsers(riders, UserRole.RIDER,
                        latitude, longitude, capacity));

        response.put("restaurants",
                createUsers(restaurants, UserRole.RESTAURANT,
                        latitude, longitude, capacity));

        response.put("customers",
                createUsers(customers, UserRole.CUSTOMER,
                        latitude, longitude, capacity));

        return response;
    }

    private List<Map<String, Object>> createUsers(
            int count,
            UserRole role,
            double latitude,
            double longitude,
            int capacity) {

        List<Map<String, Object>> result = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            User user = new User();

            user.setEmail(
                    "eval-" + UUID.randomUUID() + "@tomato.test");

            user.setPassword(
                    passwordEncoder.encode(UUID.randomUUID().toString()));

            user.setRole(role);
            user.setLatitude(latitude);
            user.setLongitude(longitude);

            User savedUser = userRepository.save(user);

            String token = jwtService.generateToken(
                    savedUser.getId(),
                    savedUser.getRole().name());

            Map<String, Object> actor = new HashMap<>();

            actor.put("id", savedUser.getId());
            actor.put("token", token);

            if (role == UserRole.RIDER) {
                actor.put("capacity", capacity);
            }

            result.add(actor);
        }

        return result;
    }
}