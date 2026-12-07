package com.mentify.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mentify.entity.enums.RoleName;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

/** Plain unit test (no Spring): token creation, tampering, expiry, wrong key, weak secret. */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-0123456789-0123456789-abcdef";
    private static final Instant T0 = Instant.parse("2026-11-29T10:00:00Z");

    private static Clock at(Instant instant) {
        return Clock.fixed(instant, ZoneId.of("Asia/Kolkata"));
    }

    private static AuthenticatedUser user() {
        return new AuthenticatedUser(7L, "arya@example.com", "hash", "Arya", RoleName.ROLE_MENTEE, true);
    }

    @Test
    void validTokenReturnsEmail() {
        JwtService jwt = new JwtService(SECRET, 60, at(T0));
        String token = jwt.generateToken(user());
        assertThat(jwt.validateAndGetEmail(token)).contains("arya@example.com");
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, 60, at(T0));
        String token = jwt.generateToken(user());
        // flip a character inside the payload section
        String[] parts = token.split("\\.");
        char c = parts[1].charAt(5);
        String tamperedPayload = parts[1].substring(0, 5) + (c == 'A' ? 'B' : 'A') + parts[1].substring(6);
        String tampered = parts[0] + "." + tamperedPayload + "." + parts[2];
        assertThat(jwt.validateAndGetEmail(tampered)).isEmpty();
    }

    @Test
    void expiredTokenIsRejected() {
        String token = new JwtService(SECRET, 60, at(T0)).generateToken(user());
        JwtService later = new JwtService(SECRET, 60, at(T0.plus(Duration.ofMinutes(61))));
        assertThat(later.validateAndGetEmail(token)).isEmpty();
    }

    @Test
    void tokenStillValidBeforeExpiry() {
        String token = new JwtService(SECRET, 60, at(T0)).generateToken(user());
        JwtService soon = new JwtService(SECRET, 60, at(T0.plus(Duration.ofMinutes(59))));
        assertThat(soon.validateAndGetEmail(token)).contains("arya@example.com");
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = new JwtService("another-secret-0123456789-0123456789-xyz12", 60, at(T0)).generateToken(user());
        assertThat(new JwtService(SECRET, 60, at(T0)).validateAndGetEmail(token)).isEmpty();
    }

    @Test
    void garbageAndEmptyTokensAreRejected() {
        JwtService jwt = new JwtService(SECRET, 60, at(T0));
        assertThat(jwt.validateAndGetEmail("not-a-jwt")).isEmpty();
        assertThat(jwt.validateAndGetEmail("")).isEmpty();
        assertThat(jwt.validateAndGetEmail(null)).isEmpty();
    }

    @Test
    void secretShorterThan32BytesPreventsStartup() {
        assertThatThrownBy(() -> new JwtService("too-short", 60, at(T0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
        assertThatThrownBy(() -> new JwtService(null, 60, at(T0)))
                .isInstanceOf(IllegalStateException.class);
    }
}
