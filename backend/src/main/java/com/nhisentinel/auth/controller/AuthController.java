package com.nhisentinel.auth.controller;

import com.nhisentinel.auth.dto.AuthResponse;
import com.nhisentinel.auth.dto.LoginRequest;
import com.nhisentinel.auth.dto.RegisterRequest;
import com.nhisentinel.auth.dto.UserProfileResponse;
import com.nhisentinel.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Registration, JWT login, and current principal profile")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new administrator user and organization")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and issue JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Get authenticated user profile and tenant context")
    public UserProfileResponse me() {
        return authService.currentUser();
    }
}

