package com.ebookstore.auth;

import com.ebookstore.auth.dto.LoginRequest;
import com.ebookstore.auth.dto.RegisterRequest;
import com.ebookstore.auth.dto.TokenResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AuthService}.
 * Uses Mockito — no Spring context, no database.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository         userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private AuthenticationManager  authManager;

    private PasswordEncoder passwordEncoder;
    private JwtService      jwtService;
    private AuthService     authService;

    private static final String JWT_SECRET =
            "testsecretvaluethatisatleast256bitslong1234567890ab";

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4); // low cost for tests
        jwtService = new JwtService(JWT_SECRET, 900_000L);
        authService = new AuthService(
                userRepository, refreshTokenRepository,
                passwordEncoder, jwtService, authManager,
                604_800_000L, 900_000L);
    }

    // ── register ─────────────────────────────────────────────────────────────

    @Test
    void register_success_returnsTokenPair() {
        RegisterRequest req = registerRequest("Alice", "alice@example.com", "Password1!");
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", UUID.randomUUID());
            return u;
        });
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TokenResponse response = authService.register(req);

        assertThat(response.getAccessToken()).isNotBlank();
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getExpiresIn()).isEqualTo(900L);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_duplicateEmail_throwsBusinessRuleException() {
        RegisterRequest req = registerRequest("Bob", "bob@example.com", "Password1!");
        when(userRepository.existsByEmail("bob@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already registered");
    }

    // ── login ─────────────────────────────────────────────────────────────────

    @Test
    void login_success_returnsTokenPair() {
        LoginRequest req = loginRequest("alice@example.com", "Password1!");
        User user = buildUser("alice@example.com", User.Role.CUSTOMER);

        when(authManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(null);
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TokenResponse response = authService.login(req);

        assertThat(response.getAccessToken()).isNotBlank();
        assertThat(response.getRefreshToken()).isNotBlank();
    }

    @Test
    void login_badCredentials_propagatesException() {
        LoginRequest req = loginRequest("alice@example.com", "wrong");
        doThrow(new BadCredentialsException("bad"))
                .when(authManager).authenticate(any());

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BadCredentialsException.class);
    }

    // ── logout ────────────────────────────────────────────────────────────────

    @Test
    void logout_revokesToken() {
        String rawToken = UUID.randomUUID().toString();
        String hash     = AuthService.sha256Hex(rawToken);

        RefreshToken stored = new RefreshToken();
        stored.setTokenHash(hash);
        stored.setRevoked(false);

        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(stored));
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        authService.logout(rawToken);

        assertThat(stored.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(stored);
    }

    @Test
    void logout_unknownToken_silentlySucceeds() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());
        // Should not throw
        assertThatCode(() -> authService.logout("unknown-token")).doesNotThrowAnyException();
    }

    // ── sha256Hex ─────────────────────────────────────────────────────────────

    @Test
    void sha256Hex_isDeterministic() {
        String input = "my-refresh-token";
        assertThat(AuthService.sha256Hex(input)).isEqualTo(AuthService.sha256Hex(input));
    }

    @Test
    void sha256Hex_isDifferentForDifferentInputs() {
        assertThat(AuthService.sha256Hex("token-a"))
                .isNotEqualTo(AuthService.sha256Hex("token-b"));
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private RegisterRequest registerRequest(String name, String email, String password) {
        RegisterRequest r = new RegisterRequest();
        r.setFullName(name);
        r.setEmail(email);
        r.setPassword(password);
        return r;
    }

    private LoginRequest loginRequest(String email, String password) {
        LoginRequest r = new LoginRequest();
        r.setEmail(email);
        r.setPassword(password);
        return r;
    }

    private User buildUser(String email, User.Role role) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", UUID.randomUUID());
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password1!"));
        u.setFullName("Test User");
        u.setRole(role);
        return u;
    }
}
