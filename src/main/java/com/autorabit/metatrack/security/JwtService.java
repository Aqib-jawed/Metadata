package com.autorabit.metatrack.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * Service responsible for generating, parsing, and validating JWTs.
 * <p>
 * Tokens are signed with HMAC-SHA256 using a secret loaded from the environment.
 * The subject is the username; the role is stored as a custom claim.
 * </p>
 */
@Component
public class JwtService {

    private final SecretKey secretKey;
    private final long expirationMs;

    /**
     * Initialises the JWT service with the secret and expiry from application properties.
     *
     * @param secret       the signing secret (must be ≥ 256 bits when UTF-8 encoded)
     * @param expirationMs token lifetime in milliseconds
     */
    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-ms}") long expirationMs) {
        this.secretKey    = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    /**
     * Generates a signed JWT for the given subject and extra claims.
     *
     * @param subject    the username to embed as the JWT subject
     * @param extraClaims additional claims to embed (e.g. {@code role})
     * @return the compact, signed JWT string
     */
    public String generateToken(String subject, Map<String, Object> extraClaims) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(subject)
                .claims(extraClaims)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    /**
     * Extracts the subject (username) from a JWT.
     *
     * @param token the compact JWT string
     * @return the subject claim
     * @throws JwtException if the token is malformed, expired, or has an invalid signature
     */
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    /**
     * Extracts the {@code role} claim from a JWT.
     *
     * @param token the compact JWT string
     * @return the role string, or {@code null} if not present
     */
    public String extractRole(String token) {
        return extractAllClaims(token).get("role", String.class);
    }

    /**
     * Validates a JWT by verifying its signature and checking it has not expired.
     *
     * @param token the compact JWT string
     * @return {@code true} if the token is valid and not expired
     */
    public boolean isTokenValid(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Returns the configured token expiry duration in milliseconds.
     *
     * @return expiration in milliseconds
     */
    public long getExpirationMs() {
        return expirationMs;
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    /**
     * Parses and returns all claims from the token after verifying the signature.
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
