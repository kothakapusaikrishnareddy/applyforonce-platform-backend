
package com.applyforonce.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String ISSUER = "applyforonce-auth";

    private String secret;
    private JwtService jwtService;
    private UUID userId;

    @BeforeEach
    void setUp() {
        byte[] keyBytes = new byte[32];
        java.security.SecureRandom random =
            new java.security.SecureRandom();
        random.nextBytes(keyBytes);

        secret = Base64.getEncoder().encodeToString(keyBytes);

        jwtService = new JwtService(secret, ISSUER, 900_000L);
        userId = UUID.randomUUID();
    }

    @Test
    void generateAccessToken_shouldContainExpectedClaims() {
        String token = jwtService.generateAccessToken(
            userId, "candidate@example.com", "CANDIDATE");

        Claims claims = jwtService.extractClaims(token);

        assertEquals(userId.toString(), claims.getSubject());
        assertEquals(ISSUER, claims.getIssuer());
        assertEquals("candidate@example.com",
            claims.get("email", String.class));
        assertEquals("CANDIDATE",
            claims.get("role", String.class));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }

    @Test
    void isTokenValid_shouldReturnTrueForValidToken() {
        String token = jwtService.generateAccessToken(
            userId, "candidate@example.com", "CANDIDATE");

        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void extractClaims_shouldRejectTokenSignedWithDifferentKey() {
        byte[] otherKeyBytes = new byte[32];
        new java.security.SecureRandom().nextBytes(otherKeyBytes);
        SecretKey otherKey = Keys.hmacShaKeyFor(otherKeyBytes);

        String token = Jwts.builder()
            .issuer(ISSUER)
            .subject(userId.toString())
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + 60_000))
            .signWith(otherKey)
            .compact();

        assertFalse(jwtService.isTokenValid(token));
    }

    @Test
    void isTokenValid_shouldReturnFalseForExpiredToken() {
        String token = Jwts.builder()
            .issuer(ISSUER)
            .subject(userId.toString())
            .issuedAt(new Date(System.currentTimeMillis() - 120_000))
            .expiration(new Date(System.currentTimeMillis() - 60_000))
            .signWith(Keys.hmacShaKeyFor(
                Base64.getDecoder().decode(secret)))
            .compact();

        assertFalse(jwtService.isTokenValid(token));
    }

    @Test
    void isTokenValid_shouldReturnFalseForMalformedToken() {
        assertFalse(jwtService.isTokenValid("not.a.valid.jwt"));
    }

    @Test
    void getAccessTokenExpirationSeconds_shouldReturn900() {
        assertEquals(900L,
            jwtService.getAccessTokenExpirationSeconds());
    }
}
