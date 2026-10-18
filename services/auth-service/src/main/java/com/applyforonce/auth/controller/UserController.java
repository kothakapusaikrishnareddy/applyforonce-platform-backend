package com.applyforonce.auth.controller;

import com.applyforonce.auth.dto.AuthResponse;
import com.applyforonce.auth.dto.LoginRequest;
import com.applyforonce.auth.dto.LoginResponse;
import com.applyforonce.auth.dto.RegisterRequest;

import com.applyforonce.auth.exception.EmailAlreadyExistsException;
import com.applyforonce.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final AuthService authService;


    @PostMapping("/register")
    public ResponseEntity<AuthResponse> registerUser(@Valid @RequestBody RegisterRequest request) throws EmailAlreadyExistsException {

        AuthResponse authResponse = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse);
    }



    @PostMapping("/login")
    public ResponseEntity<LoginResponse> loginUser(
        @Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(
        Authentication authentication) {

        UUID userId = (UUID) authentication.getPrincipal();

        log.debug("Fetching authenticated user profile for userId={}", userId);

        Map<String, Object> response = Map.of(
            "id", userId,
            "role", authentication.getAuthorities()
                .stream()
                .findFirst()
                .map(GrantedAuthority::getAuthority)
                .orElse("UNKNOWN")
        );

        return ResponseEntity.ok(response);
    }



}
