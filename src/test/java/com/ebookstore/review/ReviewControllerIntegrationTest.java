package com.ebookstore.review;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.author.AuthorRepository;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.catalog.category.CategoryRepository;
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
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the Review API endpoints.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:review_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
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
class ReviewControllerIntegrationTest {

    @Autowired MockMvc          mockMvc;
    @Autowired ObjectMapper     objectMapper;
    @Autowired JdbcTemplate     jdbcTemplate;
    @Autowired UserRepository      userRepository;
    @Autowired BookRepository      bookRepository;
    @Autowired AuthorRepository    authorRepository;
    @Autowired CategoryRepository  categoryRepository;
    @Autowired ReviewRepository    reviewRepository;
    @Autowired PasswordEncoder     passwordEncoder;

    private static final String REVIEWER_ID = "22222222-2222-2222-2222-222222222222";

    private UUID bookId;

    @BeforeEach
    void seedData() {
        // Insert the reviewer with a known UUID via JDBC to bypass Hibernate @GeneratedValue
        String hash = passwordEncoder.encode("Password1!");
        jdbcTemplate.update(
                "INSERT INTO users (id, email, password_hash, full_name, role, gift_points_balance, enabled, version, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                REVIEWER_ID, "reviewer@example.com", hash, "Reviewer", "CUSTOMER", 0, true, 0L);

        Author author = new Author();
        author.setName("Test Author");
        authorRepository.save(author);

        Category category = new Category();
        category.setName("Test Category for Reviews");
        categoryRepository.save(category);

        Book book = new Book();
        book.setTitle("Reviewable Book");
        book.setIsbn("978-0-00-000002-2");
        book.setPrice(new BigDecimal("14.99"));
        book.setAuthor(author);
        book.setCategory(category);
        book.setLanguage("English");
        bookRepository.save(book);
        bookId = book.getId();
    }

    @Test
    void getReviews_public_returns200() throws Exception {
        mockMvc.perform(get("/api/books/{bookId}/reviews", bookId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @WithMockUser(username = REVIEWER_ID, roles = "CUSTOMER")
    void submitReview_validRequest_returns201() throws Exception {
        mockMvc.perform(post("/api/books/{bookId}/reviews", bookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("rating", 4, "comment", "Really good book!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(4))
                .andExpect(jsonPath("$.comment").value("Really good book!"));
    }

    @Test
    @WithMockUser(username = REVIEWER_ID, roles = "CUSTOMER")
    void submitReview_duplicate_returns422() throws Exception {
        // First review
        mockMvc.perform(post("/api/books/{bookId}/reviews", bookId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("rating", 3))));

        // Second review — should fail
        mockMvc.perform(post("/api/books/{bookId}/reviews", bookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 5))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("already reviewed")));
    }

    @Test
    void submitReview_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/books/{bookId}/reviews", bookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 5))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = REVIEWER_ID, roles = "CUSTOMER")
    void submitReview_invalidRating_returns400() throws Exception {
        mockMvc.perform(post("/api/books/{bookId}/reviews", bookId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 6))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = REVIEWER_ID, roles = "CUSTOMER")
    void deleteReview_otherUsersReview_returns403() throws Exception {
        // Seed a review by a different user (Hibernate-generated ID is fine here)
        User other = new User();
        other.setEmail("other@example.com");
        other.setPasswordHash(passwordEncoder.encode("Password1!"));
        other.setFullName("Other");
        other.setRole(User.Role.CUSTOMER);
        userRepository.save(other);

        Book book = bookRepository.findById(bookId).orElseThrow();
        Review review = new Review();
        review.setUser(other);
        review.setBook(book);
        review.setRating((short) 3);
        reviewRepository.save(review);

        mockMvc.perform(delete("/api/reviews/{id}", review.getId()))
                .andExpect(status().isForbidden());
    }
}
