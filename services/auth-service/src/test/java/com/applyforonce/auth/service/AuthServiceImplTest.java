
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setFirstName("Krishna");
        registerRequest.setLastName("Reddy");
        registerRequest.setEmail("krishna@example.com");
        registerRequest.setPassword("StrongPass@123");
    }

    @Test
    void register_shouldCreateCandidateAndHashPassword() throws EmailAlreadyExistsException {
        when(userRepository.existsByEmail("krishna@example.com"))
            .thenReturn(false);

        when(passwordEncoder.encode("StrongPass@123"))
            .thenReturn("hashed-password");

        when(userRepository.save(any(User.class)))
            .thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setId(UUID.randomUUID());
                return user;
            });

        AuthResponse response = authService.register(registerRequest);

        assertNotNull(response);
        assertEquals("Krishna", response.firstName());
        assertEquals("Reddy", response.lastName());
        assertEquals("krishna@example.com", response.email());
        assertEquals("CANDIDATE", response.role());
        assertEquals("ACTIVE", response.status());

        verify(userRepository).existsByEmail("krishna@example.com");
        verify(passwordEncoder).encode("StrongPass@123");
        verify(userRepository).save(argThat(user ->
            user.getEmail().equals("krishna@example.com")
                && user.getPasswordHash().equals("hashed-password")
                && user.getRole() == UserRole.CANDIDATE
                && user.getStatus() == UserStatus.ACTIVE
                && user.getCreatedAt() != null
                && user.getUpdatedAt() != null
        ));
    }

    @Test
    void register_shouldNormalizeEmail() throws EmailAlreadyExistsException {
        registerRequest.setEmail("  KRISHNA@EXAMPLE.COM  ");

        when(userRepository.existsByEmail("krishna@example.com"))
            .thenReturn(false);

        when(passwordEncoder.encode("StrongPass@123"))
            .thenReturn("hashed-password");

        when(userRepository.save(any(User.class)))
            .thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setId(UUID.randomUUID());
                return user;
            });

        AuthResponse response = authService.register(registerRequest);

        assertEquals("krishna@example.com", response.email());
        verify(userRepository).existsByEmail("krishna@example.com");
    }

    @Test
    void register_shouldRejectDuplicateEmail() {
        when(userRepository.existsByEmail("krishna@example.com"))
            .thenReturn(true);

        assertThrows(
            EmailAlreadyExistsException.class,
            () -> authService.register(registerRequest)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void login_shouldReturnAccessTokenForValidCredentials() {
        UUID userId = UUID.randomUUID();

        User user = new User(
            "Krishna",
            "Reddy",
            "krishna@example.com",
            "hashed-password"
        );
        user.setId(userId);
        user.setRole(UserRole.CANDIDATE);
        user.setStatus(UserStatus.ACTIVE);

        LoginRequest request =
            new LoginRequest("  KRISHNA@EXAMPLE.COM  ", "StrongPass@123");

        when(authenticationManager.authenticate(any(
            UsernamePasswordAuthenticationToken.class)))
            .thenReturn(
                new UsernamePasswordAuthenticationToken(
                    "krishna@example.com",
                    null
                )
            );

        when(userRepository.findByEmail("krishna@example.com"))
            .thenReturn(Optional.of(user));

        when(jwtService.generateAccessToken(
            userId, "krishna@example.com", "CANDIDATE"))
            .thenReturn("test-access-token");

        when(jwtService.getAccessTokenExpirationSeconds())
            .thenReturn(900L);

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("test-access-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900L, response.expiresIn());

        verify(authenticationManager).authenticate(any(
            UsernamePasswordAuthenticationToken.class));
        verify(jwtService).generateAccessToken(
            userId, "krishna@example.com", "CANDIDATE");
    }

    @Test
    void login_shouldPropagateBadCredentials() {
        LoginRequest request =
            new LoginRequest("krishna@example.com", "WrongPassword@123");

        when(authenticationManager.authenticate(any(
            UsernamePasswordAuthenticationToken.class)))
            .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(
            BadCredentialsException.class,
            () -> authService.login(request)
        );

        verify(userRepository, never()).findByEmail(anyString());
        verify(jwtService, never()).generateAccessToken(
            any(), anyString(), anyString());
    }
}
