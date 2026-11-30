package com.ebookstore.config;

import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bootstraps the initial admin user from environment-supplied credentials.
 *
 * <h3>Contract</h3>
 * <ul>
 *   <li>Reads {@code ADMIN_EMAIL} and {@code ADMIN_PASSWORD} via
 *       {@link AdminBootstrapProperties} (bound from {@code app.admin.*}).</li>
 *   <li>If either value is missing or blank the application fails to start
 *       with a clear error message.  No insecure default credentials are
 *       ever created.</li>
 *   <li>Hashes the supplied password with the application's configured
 *       {@link PasswordEncoder} (BCrypt cost 12).</li>
 *   <li>Creates the admin user only when no user with the given email
 *       already exists (idempotent — safe to run on every restart).</li>
 *   <li>The plaintext password is <strong>never</strong> logged.</li>
 * </ul>
 *
 * <p>This bean replaces the hardcoded BCrypt hash that was present in
 * {@code V16__seed_data.sql} and was removed by {@code V19__remove_hardcoded_admin_user.sql}.
 */
@Component
public class AdminBootstrapService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapService.class);

    private final AdminBootstrapProperties props;
    private final UserRepository           userRepository;
    private final PasswordEncoder          passwordEncoder;

    public AdminBootstrapService(AdminBootstrapProperties props,
                                 UserRepository userRepository,
                                 PasswordEncoder passwordEncoder) {
        this.props           = props;
        this.userRepository  = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Runs after the application context is fully started (and after Flyway
     * migrations have completed) to ensure the admin account exists.
     *
     * @throws IllegalStateException if {@code ADMIN_EMAIL} or
     *         {@code ADMIN_PASSWORD} is missing or blank
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email    = props.getEmail();
        String password = props.getPassword();

        if (email == null || email.isBlank()) {
            throw new IllegalStateException(
                    "Admin bootstrap failed: ADMIN_EMAIL environment variable is not set. " +
                    "Set app.admin.email (env: ADMIN_EMAIL) before starting the application.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Admin bootstrap failed: ADMIN_PASSWORD environment variable is not set. " +
                    "Set app.admin.password (env: ADMIN_PASSWORD) before starting the application.");
        }

        if (userRepository.existsByEmail(email)) {
            log.info("Admin bootstrap: account '{}' already exists — skipping creation.", email);
            return;
        }

        User admin = new User();
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setFullName("Admin User");
        admin.setRole(User.Role.ADMIN);

        userRepository.save(admin);
        log.info("Admin bootstrap: created admin account '{}'.", email);
    }
}
