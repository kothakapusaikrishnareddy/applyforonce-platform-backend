
package com.applyforonce.auth.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private static final String ISSUER = "applyforonce-auth";

    private String secret;
    private SecretKey signingKey;

    private JwtService jwtService;
    private JwtAuthenticationFilter filter;
    private FilterChain filterChain;

    private UUID userId;

    @BeforeEach
    void setUp() {
        // Generate an isolated test-only 256-bit signing key.
        byte[] keyBytes = new byte[32];
        new SecureRandom().nextBytes(keyBytes);

        secret = Base64.getEncoder().encodeToString(keyBytes);
        signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));

        jwtService = new JwtService(secret, ISSUER, 900_000L);
        filter = new JwtAuthenticationFilter(jwtService);
        filterChain = mock(FilterChain.class);

        userId = UUID.randomUUID();

        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void missingToken_shouldContinueWithoutAuthentication()
        throws ServletException, IOException {

        assertRequestNotAuthenticated(null);
    }

    @Test
    void validToken_shouldAuthenticateCandidate()
        throws ServletException, IOException {

        String token = jwtService.generateAccessToken(
            userId,
            "candidate@example.com",
            "CANDIDATE"
        );

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        Authentication authentication =
            SecurityContextHolder.getContext().getAuthentication();

        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());
        assertEquals(userId, authentication.getPrincipal());

        assertTrue(authentication.getAuthorities().stream()
            .anyMatch(authority ->
                authority.getAuthority().equals("ROLE_CANDIDATE")));

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void invalidToken_shouldNotAuthenticateUser()
        throws ServletException, IOException {

        assertRequestNotAuthenticated("Bearer invalid.token.value");
    }

    @Test
    void expiredToken_shouldNotAuthenticateUser()
        throws ServletException, IOException {

        long now = System.currentTimeMillis();

        String token = Jwts.builder()
            .issuer(ISSUER)
            .subject(userId.toString())
            .claim("email", "candidate@example.com")
            .claim("role", "CANDIDATE")
            .issuedAt(new Date(now - 120_000L))
            .expiration(new Date(now - 60_000L))
            .signWith(signingKey)
            .compact();

        assertRequestNotAuthenticated("Bearer " + token);
    }

    @Test
    void unsupportedRole_shouldNotAuthenticateUser()
        throws ServletException, IOException {

        String token = jwtService.generateAccessToken(
            userId,
            "candidate@example.com",
            "UNKNOWN"
        );

        assertRequestNotAuthenticated("Bearer " + token);
    }

    @Test
    void malformedUserId_shouldNotAuthenticateUser()
        throws ServletException, IOException {

        String token = Jwts.builder()
            .issuer(ISSUER)
            .subject("not-a-uuid")
            .claim("role", "CANDIDATE")
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + 60_000L))
            .signWith(signingKey)
            .compact();

        assertRequestNotAuthenticated("Bearer " + token);
    }

    private void assertRequestNotAuthenticated(String authorization)
        throws ServletException, IOException {

        MockHttpServletRequest request = new MockHttpServletRequest();

        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertNull(
            SecurityContextHolder.getContext().getAuthentication(),
            "The request must not establish authentication"
        );

        verify(filterChain).doFilter(request, response);
    }
}
