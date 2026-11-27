package com.ebookstore.cart;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.author.AuthorRepository;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.catalog.category.CategoryRepository;
import com.ebookstore.inventory.Inventory;
import com.ebookstore.inventory.InventoryRepository;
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
 * Integration tests for the Cart API endpoints.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:cart_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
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
class CartControllerIntegrationTest {

    @Autowired MockMvc          mockMvc;
    @Autowired ObjectMapper     objectMapper;
    @Autowired JdbcTemplate     jdbcTemplate;
    @Autowired BookRepository      bookRepository;
    @Autowired AuthorRepository    authorRepository;
    @Autowired CategoryRepository  categoryRepository;
    @Autowired InventoryRepository inventoryRepository;
    @Autowired PasswordEncoder     passwordEncoder;

    private UUID bookId;

    private static final String CUSTOMER_ID = "11111111-1111-1111-1111-111111111111";

    @BeforeEach
    void seedData() {
        // Insert the user with a known UUID via JDBC to bypass Hibernate @GeneratedValue
        String hash = passwordEncoder.encode("Password1!");
        jdbcTemplate.update(
                "INSERT INTO users (id, email, password_hash, full_name, role, gift_points_balance, enabled, version, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                CUSTOMER_ID, "customer@example.com", hash, "Test Customer", "CUSTOMER", 0, true, 0L);

        Author author = new Author();
        author.setName("Test Author");
        authorRepository.save(author);

        Category category = new Category();
        category.setName("Test Category");
        categoryRepository.save(category);

        Book book = new Book();
        book.setTitle("Test Book");
        book.setIsbn("978-0-00-000001-1");
        book.setPrice(new BigDecimal("19.99"));
        book.setAuthor(author);
        book.setCategory(category);
        book.setLanguage("English");
        bookRepository.save(book);
        bookId = book.getId();

        Inventory inv = new Inventory();
        inv.setBook(book);
        inv.setQuantity(100);
        inventoryRepository.save(inv);
    }

    @Test
    @WithMockUser(username = CUSTOMER_ID, roles = "CUSTOMER")
    void getCart_authenticated_returnsEmptyCart() throws Exception {
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    void getCart_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = CUSTOMER_ID, roles = "CUSTOMER")
    void addItem_validBook_returns201() throws Exception {
        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("bookId", bookId.toString(), "quantity", 2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].bookTitle").value("Test Book"));
    }

    @Test
    @WithMockUser(username = CUSTOMER_ID, roles = "CUSTOMER")
    void addItem_unknownBook_returns404() throws Exception {
        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("bookId", UUID.randomUUID().toString(), "quantity", 1))))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = CUSTOMER_ID, roles = "CUSTOMER")
    void clearCart_returns204() throws Exception {
        mockMvc.perform(delete("/api/cart"))
                .andExpect(status().isNoContent());
    }
}
