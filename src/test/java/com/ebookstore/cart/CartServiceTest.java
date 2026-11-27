package com.ebookstore.cart;

import com.ebookstore.cart.dto.*;
import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link CartService}.
 */
@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock private CartRepository     cartRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private BookRepository     bookRepository;
    @Mock private UserRepository     userRepository;

    @InjectMocks
    private CartService cartService;

    private UUID userId;
    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user   = buildUser(userId);
        book   = buildBook("Clean Code", new BigDecimal("29.99"));
    }

    // ── getCart ───────────────────────────────────────────────────────────────

    @Test
    void getCart_existingCart_returnsCartResponse() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart cart = buildCart(userId, user);
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

            CartResponse response = cartService.getCart();
            assertThat(response.getCartId()).isEqualTo(cart.getId());
            assertThat(response.getItems()).isEmpty();
        }
    }

    @Test
    void getCart_noExistingCart_returnsEmptyCart() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            CartResponse response = cartService.getCart();
            assertThat(response.getItems()).isEmpty();
            assertThat(response.getTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    // ── addItem ───────────────────────────────────────────────────────────────

    @Test
    void addItem_newBook_addsToCart() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart cart = buildCart(userId, user);
            when(bookRepository.findByIdAndActiveTrue(book.getId())).thenReturn(Optional.of(book));
            when(cartRepository.findByUserId(userId))
                    .thenReturn(Optional.of(cart))
                    .thenReturn(Optional.of(cart));
            when(cartItemRepository.findByCartIdAndBookId(cart.getId(), book.getId()))
                    .thenReturn(Optional.empty());
            when(cartItemRepository.save(any())).thenAnswer(inv -> {
                CartItem item = inv.getArgument(0);
                ReflectionTestUtils.setField(item, "id", UUID.randomUUID());
                cart.getItems().add(item);
                return item;
            });

            AddToCartRequest request = new AddToCartRequest();
            request.setBookId(book.getId());
            request.setQuantity(2);

            CartResponse response = cartService.addItem(request);
            assertThat(response.getItems()).hasSize(1);
            assertThat(response.getItems().get(0).getQuantity()).isEqualTo(2);
        }
    }

    @Test
    void addItem_existingBook_incrementsQuantity() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart cart = buildCart(userId, user);
            CartItem existing = buildCartItem(cart, book, 3);
            cart.getItems().add(existing);
            when(bookRepository.findByIdAndActiveTrue(book.getId())).thenReturn(Optional.of(book));
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
            when(cartItemRepository.findByCartIdAndBookId(cart.getId(), book.getId()))
                    .thenReturn(Optional.of(existing));

            AddToCartRequest request = new AddToCartRequest();
            request.setBookId(book.getId());
            request.setQuantity(2);

            cartService.addItem(request);

            assertThat(existing.getQuantity()).isEqualTo(5);
        }
    }

    @Test
    void addItem_bookNotFound_throwsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(bookRepository.findByIdAndActiveTrue(any())).thenReturn(Optional.empty());

            AddToCartRequest request = new AddToCartRequest();
            request.setBookId(UUID.randomUUID());

            assertThatThrownBy(() -> cartService.addItem(request))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ── updateItem ────────────────────────────────────────────────────────────

    @Test
    void updateItem_updatesQuantity() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart cart = buildCart(userId, user);
            CartItem item = buildCartItem(cart, book, 1);
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
            when(cartItemRepository.findByIdAndCartId(item.getId(), cart.getId()))
                    .thenReturn(Optional.of(item));
            when(cartItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateCartItemRequest request = new UpdateCartItemRequest();
            request.setQuantity(5);

            cartService.updateItem(item.getId(), request);

            assertThat(item.getQuantity()).isEqualTo(5);
        }
    }

    // ── removeItem ────────────────────────────────────────────────────────────

    @Test
    void removeItem_removesFromCart() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart cart = buildCart(userId, user);
            CartItem item = buildCartItem(cart, book, 1);
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
            when(cartItemRepository.findByIdAndCartId(item.getId(), cart.getId()))
                    .thenReturn(Optional.of(item));

            cartService.removeItem(item.getId());

            verify(cartItemRepository).delete(item);
        }
    }

    // ── clearCart ─────────────────────────────────────────────────────────────

    @Test
    void clearCart_removesAllItems() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart cart = buildCart(userId, user);
            CartItem item = buildCartItem(cart, book, 2);
            cart.getItems().add(item);
            when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
            when(cartRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            cartService.clearCart();

            assertThat(cart.getItems()).isEmpty();
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private User buildUser(UUID id) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail("alice@example.com");
        u.setFullName("Alice");
        u.setRole(User.Role.CUSTOMER);
        return u;
    }

    private Book buildBook(String title, BigDecimal price) {
        Author author = new Author();
        ReflectionTestUtils.setField(author, "id", UUID.randomUUID());
        author.setName("Test Author");

        Category category = new Category();
        ReflectionTestUtils.setField(category, "id", UUID.randomUUID());
        category.setName("Test Category");

        Book b = new Book();
        ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
        b.setTitle(title);
        b.setIsbn("9780000000001");
        b.setPrice(price);
        b.setAuthor(author);
        b.setCategory(category);
        return b;
    }

    private Cart buildCart(UUID userId, User user) {
        Cart c = new Cart();
        ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(c, "items", new ArrayList<>());
        c.setUser(user);
        return c;
    }

    private CartItem buildCartItem(Cart cart, Book book, int qty) {
        CartItem item = new CartItem();
        ReflectionTestUtils.setField(item, "id", UUID.randomUUID());
        item.setCart(cart);
        item.setBook(book);
        item.setQuantity(qty);
        return item;
    }
}
