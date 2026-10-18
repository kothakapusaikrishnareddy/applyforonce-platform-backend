package com.applyforonce.auth.service;


import com.applyforonce.auth.dto.AuthResponse;
import com.applyforonce.auth.dto.LoginRequest;
import com.applyforonce.auth.dto.LoginResponse;
import com.applyforonce.auth.dto.RegisterRequest;
import com.applyforonce.auth.entity.User;
import com.applyforonce.auth.entity.UserRole;
import com.applyforonce.auth.entity.UserStatus;
import com.applyforonce.auth.exception.EmailAlreadyExistsException;
import com.applyforonce.auth.repository.UserRepository;
import com.applyforonce.auth.security.JwtService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.Authentication;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Locale;


@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;


    @Override
    @Transactional
    public AuthResponse register(RegisterRequest registerRequest) throws EmailAlreadyExistsException {

        String normalizedEmail = registerRequest.getEmail()
            .trim()
            .toLowerCase(Locale.ROOT);

        log.info("User registration started");

        if(userRepository.existsByEmail(normalizedEmail)){

            log.warn("User registration rejected: email already exists");
            throw new EmailAlreadyExistsException("Email already exists. Please login");
        }

        Instant now = Instant.now();

        User user = new User(
            registerRequest.getFirstName().trim(),
            registerRequest.getLastName().trim(),
            normalizedEmail,
            passwordEncoder.encode(registerRequest.getPassword())
        );

        user.setRole(UserRole.CANDIDATE);
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        User savedUser = userRepository.save(user);

        log.info(
            "User registration completed successfully. userId={}",
            savedUser.getId()
        );


        return new AuthResponse(
            savedUser.getId(),
            savedUser.getFirstName(),
            savedUser.getLastName(),
            savedUser.getEmail(),
            savedUser.getRole().name(),
            savedUser.getStatus().name()
        );
    }


    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = request.email()
            .trim()
            .toLowerCase(Locale.ROOT);

        log.info("User login attempt received");

        // Spring Security verifies the email and password.
        Authentication authentication =
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    normalizedEmail,
                    request.password()
                )
            );

        // Retrieve the authenticated user's database record.
        User user = userRepository.findByEmail(normalizedEmail)
            .orElseThrow(() ->
                new IllegalStateException(
                    "Authenticated user was not found"
                )
            );

        // Generate a short-lived JWT for this user.
        String accessToken = jwtService.generateAccessToken(
            user.getId(),
            user.getEmail(),
            user.getRole().name()
        );

        log.info(
            "User login successful. userId={}",
            user.getId()
        );

        return new LoginResponse(
            accessToken,
            "Bearer",
            jwtService.getAccessTokenExpirationSeconds()
        );
    }

}
