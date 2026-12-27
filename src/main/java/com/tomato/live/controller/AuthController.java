package com.tomato.live.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.tomato.live.dto.RegisterRequest;
import com.tomato.live.service.AuthService;

import jakarta.validation.Valid;
import com.tomato.live.dto.LoginRequest;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public String register(
            @Valid @RequestBody RegisterRequest request) {

        return authService.register(request);
    }
    @PostMapping("/login")
    public String login(@Valid @RequestBody LoginRequest request) {

        return authService.login(
                request.getEmail(),
                request.getPassword()
        );
    }
}