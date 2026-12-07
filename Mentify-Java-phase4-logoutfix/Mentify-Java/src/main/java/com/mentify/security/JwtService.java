package com.mentify.security;

import com.mentify.config.MentifyProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Creates and validates JWTs (HS256). The signing secret comes from JWT_SECRET and must be at
 * least 32 bytes, otherwise the application refuses to start.
 * The token carries only the e-mail (subject) and role for information; authorisation always
 * uses the role loaded from the database.
 */
@Service
public class JwtService {

    static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final Duration expiry;
    private final Clock clock;

    @Autowired
    public JwtService(MentifyProperties properties, Clock clock) {
        this(properties.jwt().secret(), properties.jwt().expiryMinutes(), clock);
    }

    public JwtService(String secret, long expiryMinutes, Clock clock) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must be set and at least " + MIN_SECRET_BYTES + " bytes long");
        }
        if (expiryMinutes <= 0) {
            throw new IllegalStateException("JWT expiry must be positive");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiry = Duration.ofMinutes(expiryMinutes);
        this.clock = clock;
    }

    public String generateToken(AuthenticatedUser user) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiry)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** Returns the e-mail if the token is genuine (signature, HS256, not expired); empty otherwise. */
    public Optional<String> validateAndGetEmail(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            var jws = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token);
            if (!"HS256".equals(jws.getHeader().getAlgorithm())) {
                return Optional.empty();
            }
            Claims claims = jws.getPayload();
            return Optional.ofNullable(claims.getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public Duration getExpiry() {
        return expiry;
    }
}
