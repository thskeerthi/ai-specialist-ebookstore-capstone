package com.ebookstore.config;

import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AdminBootstrapService}.
 */
@ExtendWith(MockitoExtension.class)
class AdminBootstrapServiceTest {

    @Mock private UserRepository userRepository;

    // Use a low BCrypt cost (4) to keep unit tests fast
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private AdminBootstrapProperties props;
    private AdminBootstrapService     service;

    @BeforeEach
    void setUp() {
        props = new AdminBootstrapProperties();
        service = new AdminBootstrapService(props, userRepository, passwordEncoder);
    }

    // ── Happy path ────────────────────────────────────────────────────────────

    @Test
    void run_newEmail_createsAdminUser() throws Exception {
        props.setEmail("admin@example.com");
        props.setPassword("StrongPass@99");
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getEmail()).isEqualTo("admin@example.com");
        assertThat(saved.getRole()).isEqualTo(User.Role.ADMIN);
        // Password must be stored as BCrypt hash, not plaintext
        assertThat(saved.getPasswordHash()).startsWith("$2a$");
        assertThat(passwordEncoder.matches("StrongPass@99", saved.getPasswordHash())).isTrue();
    }

    @Test
    void run_existingEmail_skipsCreation() throws Exception {
        props.setEmail("admin@example.com");
        props.setPassword("StrongPass@99");
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(true);

        service.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any());
    }

    @Test
    void run_isIdempotent_secondCallDoesNotCreateDuplicate() throws Exception {
        props.setEmail("admin@example.com");
        props.setPassword("StrongPass@99");
        when(userRepository.existsByEmail("admin@example.com"))
                .thenReturn(false)   // first call → create
                .thenReturn(true);   // second call → skip

        service.run(new DefaultApplicationArguments());
        service.run(new DefaultApplicationArguments());

        verify(userRepository, times(1)).save(any());
    }

    // ── Validation — missing credentials must abort startup ───────────────────

    @Test
    void run_missingEmail_throwsIllegalStateException() {
        props.setEmail(null);
        props.setPassword("StrongPass@99");

        assertThatThrownBy(() -> service.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_EMAIL");

        verify(userRepository, never()).existsByEmail(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void run_blankEmail_throwsIllegalStateException() {
        props.setEmail("   ");
        props.setPassword("StrongPass@99");

        assertThatThrownBy(() -> service.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_EMAIL");
    }

    @Test
    void run_missingPassword_throwsIllegalStateException() {
        props.setEmail("admin@example.com");
        props.setPassword(null);

        assertThatThrownBy(() -> service.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_PASSWORD");

        verify(userRepository, never()).save(any());
    }

    @Test
    void run_blankPassword_throwsIllegalStateException() {
        props.setEmail("admin@example.com");
        props.setPassword("");

        assertThatThrownBy(() -> service.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_PASSWORD");
    }

    // ── Security — plaintext password must never appear in the hash ───────────

    @Test
    void run_passwordHashDoesNotContainPlaintext() throws Exception {
        String plaintext = "SuperSecret@42";
        props.setEmail("admin@example.com");
        props.setPassword(plaintext);
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).doesNotContain(plaintext);
    }
}
