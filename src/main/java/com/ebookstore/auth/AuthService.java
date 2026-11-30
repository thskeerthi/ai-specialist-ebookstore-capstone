package com.ebookstore.auth;

import com.ebookstore.auth.dto.LoginRequest;
import com.ebookstore.auth.dto.RegisterRequest;
import com.ebookstore.auth.dto.TokenResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Authentication service — handles registration, login, token refresh, and logout.
 *
 * <p>Refresh tokens are stored as SHA-256 hex digests. The raw value is returned to the
 * client once and never stored again, matching design §5.1 (§9 assumption 9).
 */
@Service
@Transactional
public class AuthService {

    private final UserRepository         userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder        passwordEncoder;
    private final JwtService             jwtService;
    private final AuthenticationManager  authManager;
    private final long                   refreshTokenExpiryMs;
    private final long                   accessTokenExpiryMs;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authManager,
            @Value("${app.jwt.refresh-token-expiry}") long refreshTokenExpiryMs,
            @Value("${app.jwt.access-token-expiry}")  long accessTokenExpiryMs) {

        this.userRepository         = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder        = passwordEncoder;
        this.jwtService             = jwtService;
        this.authManager            = authManager;
        this.refreshTokenExpiryMs   = refreshTokenExpiryMs;
        this.accessTokenExpiryMs    = accessTokenExpiryMs;
    }

    // ── Register ──────────────────────────────────────────────────────────────

    /**
     * Registers a new customer account.
     *
     * @throws BusinessRuleException if the email is already taken
     */
    public TokenResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessRuleException("Email already registered: " + request.getEmail());
        }

        User user = new User();
        user.setEmail(request.getEmail().toLowerCase().strip());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().strip());
        user.setRole(User.Role.CUSTOMER);

        userRepository.save(user);

        return issueTokenPair(user);
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    /**
     * Authenticates a user and returns an access + refresh token pair.
     * Spring Security's {@link AuthenticationManager} handles credential
     * verification and throws {@link org.springframework.security.authentication.BadCredentialsException}
     * or {@link org.springframework.security.authentication.DisabledException} on failure.
     */
    public TokenResponse login(LoginRequest request) {
        authManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail().toLowerCase().strip(),
                        request.getPassword()));

        User user = userRepository.findByEmail(request.getEmail().toLowerCase().strip())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", request.getEmail()));

        return issueTokenPair(user);
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    /**
     * Issues a new access + refresh token pair given a valid, non-revoked,
     * non-expired refresh token.
     *
     * <p>F-11 fix: the old refresh token is revoked and a new one is issued
     * on every call, eliminating the 7-day replay window if a token is stolen.
     *
     * @throws BusinessRuleException if the token is invalid, revoked, or expired
     */
    public TokenResponse refresh(String rawRefreshToken) {
        String hash = sha256Hex(rawRefreshToken);

        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessRuleException("Invalid refresh token"));

        if (stored.isRevoked()) {
            throw new BusinessRuleException("Refresh token has been revoked");
        }
        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw new BusinessRuleException("Refresh token has expired");
        }

        // Revoke the used token (rotation — prevents replay attacks)
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        // Issue a fresh token pair
        User user = stored.getUser();
        return issueTokenPair(user);
    }

    // ── Logout ────────────────────────────────────────────────────────────────

    /**
     * Revokes the supplied refresh token (marks it {@code revoked = true}).
     * Silently succeeds if the token is not found (idempotent).
     */
    public void logout(String rawRefreshToken) {
        String hash = sha256Hex(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
            rt.setRevoked(true);
            refreshTokenRepository.save(rt);
        });
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    /**
     * Creates and persists an access + refresh token pair for the given user.
     */
    private TokenResponse issueTokenPair(User user) {
        String rawRefreshToken = UUID.randomUUID().toString();
        String hash            = sha256Hex(rawRefreshToken);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hash);
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshTokenExpiryMs));
        refreshTokenRepository.save(refreshToken);

        String accessToken = jwtService.generateAccessToken(
                user.getId(), user.getEmail(), user.getRole().name());

        return new TokenResponse(accessToken, rawRefreshToken, accessTokenExpiryMs / 1000);
    }

    /**
     * Computes the SHA-256 hex digest of the given string.
     * Used to hash refresh tokens before database storage.
     */
    static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
