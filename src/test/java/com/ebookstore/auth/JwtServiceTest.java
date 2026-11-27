package com.ebookstore.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link JwtService}.
 * No Spring context — tests the service in isolation.
 */
class JwtServiceTest {

    private static final String SECRET =
            "testsecretvaluethatisatleast256bitslong1234567890ab";
    private static final long EXPIRY_MS = 900_000L; // 15 min

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, EXPIRY_MS);
    }

    @Test
    void generateAndValidate_happyPath() {
        UUID   userId = UUID.randomUUID();
        String email  = "test@example.com";
        String role   = "CUSTOMER";

        String token = jwtService.generateAccessToken(userId, email, role);

        assertThat(token).isNotBlank();
        assertThat(jwtService.isTokenValid(token)).isTrue();
    }

    @Test
    void extractClaims_matchInput() {
        UUID   userId = UUID.randomUUID();
        String email  = "alice@example.com";
        String role   = "ADMIN";

        String token = jwtService.generateAccessToken(userId, email, role);

        assertThat(jwtService.extractUserId(token)).isEqualTo(userId.toString());
        assertThat(jwtService.extractEmail(token)).isEqualTo(email);
        assertThat(jwtService.extractRole(token)).isEqualTo(role);
    }

    @Test
    void expiry_isInFuture() {
        String token = jwtService.generateAccessToken(
                UUID.randomUUID(), "user@example.com", "CUSTOMER");

        assertThat(jwtService.extractExpiry(token)).isAfter(Instant.now());
    }

    @Test
    void isTokenValid_returnsFalse_forTamperedToken() {
        String token = jwtService.generateAccessToken(
                UUID.randomUUID(), "user@example.com", "CUSTOMER");
        // Corrupt the signature by flipping one char in the third segment
        String[] parts   = token.split("\\.");
        String corrupted = parts[0] + "." + parts[1] + "."
                + parts[2].replace('a', 'z').replace('z', 'A');
        // Edge-case: if no substitution happened, just truncate the signature
        String tampered  = corrupted.equals(token) ? token.substring(0, token.length() - 2) : corrupted;

        assertThat(jwtService.isTokenValid(tampered)).isFalse();
    }

    @Test
    void isTokenValid_returnsFalse_forExpiredToken() {
        JwtService shortLived = new JwtService(SECRET, 1L); // 1 ms expiry
        String token = shortLived.generateAccessToken(
                UUID.randomUUID(), "user@example.com", "CUSTOMER");

        // Brief sleep to ensure expiry
        try { Thread.sleep(50); } catch (InterruptedException ignored) {}

        assertThat(shortLived.isTokenValid(token)).isFalse();
    }

    @Test
    void isTokenValid_returnsFalse_forBlankToken() {
        assertThat(jwtService.isTokenValid("")).isFalse();
        assertThat(jwtService.isTokenValid("   ")).isFalse();
    }

    @Test
    void isTokenValid_returnsFalse_forWrongSecret() {
        JwtService other = new JwtService("completelydifferentsecretvaluethatisvalid1234567890", EXPIRY_MS);
        String token = other.generateAccessToken(UUID.randomUUID(), "user@example.com", "CUSTOMER");

        assertThat(jwtService.isTokenValid(token)).isFalse();
    }
}
