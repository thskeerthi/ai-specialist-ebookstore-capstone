package com.ebookstore.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the admin user-management endpoints:
 *   GET /api/admin/users       (#47 — paginated user list)
 *   GET /api/admin/users/{id}  (#48 — user detail)
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:admin_user_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.jwt.secret=testsecretvaluethatisatleast256bitslong1234567890ab",
        "app.jwt.access-token-expiry=900000",
        "app.jwt.refresh-token-expiry=604800000"
})
@Transactional
class AdminUserControllerIntegrationTest {

    @Autowired MockMvc       mockMvc;
    @Autowired ObjectMapper  objectMapper;
    @Autowired JdbcTemplate  jdbcTemplate;
    @Autowired PasswordEncoder passwordEncoder;

    private static final String ADMIN_ID    = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
    private static final String CUSTOMER_ID = "cccccccc-cccc-cccc-cccc-cccccccccccc";

    @BeforeEach
    void seedUsers() {
        String hash = passwordEncoder.encode("Password1!");
        jdbcTemplate.update(
                "INSERT INTO users (id, email, password_hash, full_name, role, " +
                "gift_points_balance, enabled, version, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                ADMIN_ID, "admin@example.com", hash, "Admin User", "ADMIN", 0, true, 0L);
        jdbcTemplate.update(
                "INSERT INTO users (id, email, password_hash, full_name, role, " +
                "gift_points_balance, enabled, version, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                CUSTOMER_ID, "customer@example.com", hash, "Customer User", "CUSTOMER", 50, true, 0L);
    }

    // ── GET /api/admin/users ──────────────────────────────────────────────────

    @Test
    @WithMockUser(username = ADMIN_ID, roles = "ADMIN")
    void listUsers_asAdmin_returns200WithPage() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                // At least the two users seeded in @BeforeEach (bootstrap admin may also be present)
                .andExpect(jsonPath("$.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.content[0].email").exists())
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(username = CUSTOMER_ID, roles = "CUSTOMER")
    void listUsers_asCustomer_returns403() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    void listUsers_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /api/admin/users/{id} ─────────────────────────────────────────────

    @Test
    @WithMockUser(username = ADMIN_ID, roles = "ADMIN")
    void getUser_asAdmin_existingId_returns200() throws Exception {
        mockMvc.perform(get("/api/admin/users/{id}", CUSTOMER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(CUSTOMER_ID))
                .andExpect(jsonPath("$.email").value("customer@example.com"))
                .andExpect(jsonPath("$.fullName").value("Customer User"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.giftPointsBalance").value(50))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(username = ADMIN_ID, roles = "ADMIN")
    void getUser_asAdmin_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/admin/users/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = CUSTOMER_ID, roles = "CUSTOMER")
    void getUser_asCustomer_returns403() throws Exception {
        mockMvc.perform(get("/api/admin/users/{id}", CUSTOMER_ID))
                .andExpect(status().isForbidden());
    }

    @Test
    void getUser_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/admin/users/{id}", CUSTOMER_ID))
                .andExpect(status().isUnauthorized());
    }
}
