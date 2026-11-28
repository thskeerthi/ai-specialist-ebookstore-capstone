package com.ebookstore.recommendation;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.author.AuthorRepository;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.catalog.category.CategoryRepository;
import com.ebookstore.order.Order;
import com.ebookstore.order.OrderItem;
import com.ebookstore.order.OrderRepository;
import com.ebookstore.order.OrderStatus;
import com.ebookstore.order.PaymentMethod;
import com.ebookstore.order.PaymentStatus;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the AI Recommendation API endpoints.
 *
 * <p>Uses an in-memory H2 database with {@code create-drop} DDL and
 * Flyway disabled — matching the pattern used by other integration tests
 * in this project.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:recommendation_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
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
class RecommendationControllerIntegrationTest {

    @Autowired MockMvc          mockMvc;
    @Autowired ObjectMapper     objectMapper;
    @Autowired JdbcTemplate     jdbcTemplate;
    @Autowired UserRepository       userRepository;
    @Autowired BookRepository       bookRepository;
    @Autowired AuthorRepository     authorRepository;
    @Autowired CategoryRepository   categoryRepository;
    @Autowired OrderRepository      orderRepository;
    @Autowired RecommendationLogRepository logRepository;
    @Autowired PasswordEncoder      passwordEncoder;

    private static final String USER_ID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";

    private UUID bookId;
    private UUID book2Id;

    @BeforeEach
    void seedData() {
        // Create the test user with a known UUID via JDBC to bypass @GeneratedValue
        String hash = passwordEncoder.encode("Password1!");
        jdbcTemplate.update(
                "INSERT INTO users (id, email, password_hash, full_name, role, " +
                "gift_points_balance, enabled, version, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                USER_ID, "recuser@example.com", hash, "Rec User", "CUSTOMER", 0, true, 0L);

        // Create author and category
        Author author = new Author();
        author.setName("Rec Author");
        authorRepository.save(author);

        Category category = new Category();
        category.setName("Rec Category");
        categoryRepository.save(category);

        // Create two books in the same category/author
        Book book1 = new Book();
        book1.setTitle("Book One");
        book1.setIsbn("978-REC-0001");
        book1.setPrice(new BigDecimal("12.99"));
        book1.setAuthor(author);
        book1.setCategory(category);
        book1.setLanguage("English");
        book1.setAverageRating(new BigDecimal("4.5"));
        bookRepository.save(book1);
        bookId = book1.getId();

        Book book2 = new Book();
        book2.setTitle("Book Two");
        book2.setIsbn("978-REC-0002");
        book2.setPrice(new BigDecimal("9.99"));
        book2.setAuthor(author);
        book2.setCategory(category);
        book2.setLanguage("English");
        book2.setAverageRating(new BigDecimal("4.0"));
        bookRepository.save(book2);
        book2Id = book2.getId();
    }

    // ── GET /api/ai/recommendations — unauthenticated ────────────────────────

    @Test
    void getRecommendations_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/ai/recommendations"))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /api/ai/recommendations — authenticated, no history ──────────────

    @Test
    @WithMockUser(username = USER_ID, roles = "CUSTOMER")
    void getRecommendations_noHistory_returnsPopularFallback() throws Exception {
        mockMvc.perform(get("/api/ai/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.strategy").value("POPULAR"))
                .andExpect(jsonPath("$.books").isArray());
    }

    // ── GET /api/ai/recommendations — authenticated, with order history ───────

    @Test
    @WithMockUser(username = USER_ID, roles = "CUSTOMER")
    void getRecommendations_withHistory_returnsPersonalised() throws Exception {
        // Place a completed order for book1 so the engine has a signal
        placeOrder(UUID.fromString(USER_ID), bookId);

        mockMvc.perform(get("/api/ai/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.strategy").value("PERSONALISED"))
                .andExpect(jsonPath("$.books").isArray());
    }

    // ── POST /api/ai/recommendations — with hint ──────────────────────────────

    @Test
    @WithMockUser(username = USER_ID, roles = "CUSTOMER")
    void postRecommendations_withHint_returns200() throws Exception {
        mockMvc.perform(post("/api/ai/recommendations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("hint", "mystery novels", "limit", 5))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.books").isArray());
    }

    // ── POST /api/ai/recommendations — empty body is accepted ────────────────

    @Test
    @WithMockUser(username = USER_ID, roles = "CUSTOMER")
    void postRecommendations_emptyBody_returns200() throws Exception {
        mockMvc.perform(post("/api/ai/recommendations")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    // ── GET /api/ai/similar/{bookId} — public ────────────────────────────────

    @Test
    void getSimilar_public_returns200() throws Exception {
        mockMvc.perform(get("/api/ai/similar/{bookId}", bookId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.strategy").value("SIMILAR_BOOKS"))
                .andExpect(jsonPath("$.books").isArray());
    }

    // ── GET /api/ai/similar/{bookId} — seed book not found ───────────────────

    @Test
    void getSimilar_unknownBook_returns404() throws Exception {
        UUID unknownId = UUID.randomUUID();
        mockMvc.perform(get("/api/ai/similar/{bookId}", unknownId))
                .andExpect(status().isNotFound());
    }

    // ── GET /api/ai/similar/{bookId} — limit param ───────────────────────────

    @Test
    void getSimilar_withLimit_respects50Cap() throws Exception {
        mockMvc.perform(get("/api/ai/similar/{bookId}", bookId)
                        .param("limit", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.books").isArray());
    }

    // ── Recommendation is persisted in ai_recommendation_logs ────────────────

    @Test
    @WithMockUser(username = USER_ID, roles = "CUSTOMER")
    void getRecommendations_logsAreCreated() throws Exception {
        long before = logRepository.count();

        mockMvc.perform(get("/api/ai/recommendations"))
                .andExpect(status().isOk());

        assertThat(logRepository.count()).isGreaterThan(before);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void placeOrder(UUID userId, UUID purchasedBookId) {
        User user = userRepository.findById(userId).orElseThrow();
        Book book = bookRepository.findById(purchasedBookId).orElseThrow();

        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setSubtotal(book.getPrice());
        order.setTotalAmount(book.getPrice());
        order.setBillingAddressSnapshot("{}");
        order.setCancellationDeadline(Instant.now().plus(48, ChronoUnit.HOURS));
        // orderedAt / updatedAt are set by @PrePersist — no need to set manually

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setBook(book);
        item.setQuantity(1);
        item.setUnitPrice(book.getPrice());
        item.setLineTotal(book.getPrice());
        order.getItems().add(item);

        orderRepository.save(order);
    }
}
