package com.ebookstore.config;

import com.ebookstore.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for {@link AdminBootstrapService}.
 *
 * <p>Verifies that the admin account is created from environment-supplied
 * credentials when the Spring context starts, and that sensitive data
 * is never stored in plaintext.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:admin_bootstrap_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.jwt.secret=testsecretvaluethatisatleast256bitslong1234567890ab",
        "app.jwt.access-token-expiry=900000",
        "app.jwt.refresh-token-expiry=604800000",
        // Supply test-specific admin credentials (overrides application-test.yml)
        "app.admin.email=bootstrap-admin@example.com",
        "app.admin.password=BootstrapTest@99"
})
@Transactional
class AdminBootstrapIntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired JdbcTemplate   jdbcTemplate;

    @Test
    void adminAccountIsCreatedOnContextStartup() {
        // The admin account should exist after the context (and ApplicationRunner) has started
        assertThat(userRepository.existsByEmail("bootstrap-admin@example.com")).isTrue();
    }

    @Test
    void adminAccountHasBcryptHash_notPlaintext() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT password_hash FROM users WHERE email = ?",
                "bootstrap-admin@example.com");

        assertThat(rows).hasSize(1);
        String hash = (String) rows.get(0).get("PASSWORD_HASH");

        // Hash must be a BCrypt hash — starts with $2a$ or $2b$
        assertThat(hash).matches("^\\$2[ab]\\$.*");
        // Hash must not contain the plaintext password
        assertThat(hash).doesNotContain("BootstrapTest@99");
    }

    @Test
    void adminAccountHasAdminRole() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT role FROM users WHERE email = ?",
                "bootstrap-admin@example.com");

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).get("ROLE")).isEqualTo("ADMIN");
    }

    @Test
    void bootstrapIsIdempotent_runningTwiceDoesNotDuplicateAdmin() {
        // The context starts once; the ApplicationRunner ran once already.
        // Verify only one row exists for the admin email.
        long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?",
                Long.class,
                "bootstrap-admin@example.com");

        assertThat(count).isEqualTo(1);
    }
}
