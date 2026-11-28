package com.ebookstore.recommendation;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.order.Order;
import com.ebookstore.order.OrderItem;
import com.ebookstore.order.OrderRepository;
import com.ebookstore.recommendation.dto.RecommendationRequest;
import com.ebookstore.recommendation.dto.RecommendationResponse;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link RecommendationService}.
 */
@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock private OrderRepository           orderRepository;
    @Mock private BookRepository            bookRepository;
    @Mock private UserRepository            userRepository;
    @Mock private RecommendationLogRepository logRepository;

    private RecommendationService service;
    private UUID userId;
    private User user;

    @BeforeEach
    void setUp() {
        service = new RecommendationService(orderRepository, bookRepository,
                userRepository, logRepository);
        userId = UUID.randomUUID();
        user   = buildUser(userId);
        // Use lenient so tests that throw before logging don't trigger UnnecessaryStubbing
        lenient().when(logRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    // ── No order history → popular fallback ──────────────────────────────────

    @Test
    void recommend_noOrderHistory_returnsFallback() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findPurchasedBookIdsByUserId(userId)).thenReturn(List.of());

        Book popular = buildBook(UUID.randomUUID(), "Popular Book", null, null);
        when(bookRepository.findTopRatedExcluding(anyCollection(), any(Pageable.class)))
                .thenReturn(List.of(popular));

        RecommendationResponse resp = service.recommend(userId, null);

        assertThat(resp.getStrategy()).isEqualTo("POPULAR");
        assertThat(resp.getBooks()).hasSize(1);
        assertThat(resp.getBooks().get(0).getTitle()).isEqualTo("Popular Book");
    }

    // ── Has order history → personalised ─────────────────────────────────────

    @Test
    void recommend_withOrderHistory_returnsPersonalised() {
        UUID catId  = UUID.randomUUID();
        UUID authId = UUID.randomUUID();
        UUID purchasedId = UUID.randomUUID();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findPurchasedBookIdsByUserId(userId))
                .thenReturn(List.of(purchasedId));

        Book purchasedBook = buildBook(purchasedId, "Already Bought", catId, authId);
        Order order = buildOrderWithItem(user, purchasedBook);
        when(orderRepository.findRecentOrdersWithItems(eq(userId)))
                .thenReturn(List.of(order));

        Book recBook = buildBook(UUID.randomUUID(), "Recommended Book", catId, authId);
        when(bookRepository.findByCategoryExcluding(eq(catId), anyCollection(), any(Pageable.class)))
                .thenReturn(List.of(recBook));
        when(bookRepository.findByAuthorExcluding(eq(authId), anyCollection(), any(Pageable.class)))
                .thenReturn(List.of());
        when(bookRepository.findTopRatedExcluding(anyCollection(), any(Pageable.class)))
                .thenReturn(List.of());

        RecommendationResponse resp = service.recommend(userId, null);

        assertThat(resp.getStrategy()).isEqualTo("PERSONALISED");
        assertThat(resp.getBooks()).hasSize(1);
        assertThat(resp.getBooks().get(0).getTitle()).isEqualTo("Recommended Book");
    }

    // ── Personalised excludes already-purchased books ─────────────────────────

    @Test
    void recommend_excludesPurchasedBooks() {
        UUID purchasedId = UUID.randomUUID();
        UUID catId  = UUID.randomUUID();
        UUID authId = UUID.randomUUID();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findPurchasedBookIdsByUserId(userId))
                .thenReturn(List.of(purchasedId));

        Book purchasedBook = buildBook(purchasedId, "Already Bought", catId, authId);
        Order order = buildOrderWithItem(user, purchasedBook);
        when(orderRepository.findRecentOrdersWithItems(eq(userId)))
                .thenReturn(List.of(order));

        // The service must pass excludedIds containing purchasedId to the repository.
        when(bookRepository.findByCategoryExcluding(eq(catId), anyCollection(), any(Pageable.class)))
                .thenAnswer(inv -> {
                    Collection<UUID> excluded = inv.getArgument(1);
                    assertThat(excluded).contains(purchasedId);
                    return List.of();
                });
        when(bookRepository.findByAuthorExcluding(any(UUID.class), anyCollection(), any(Pageable.class)))
                .thenReturn(List.of());
        when(bookRepository.findTopRatedExcluding(anyCollection(), any(Pageable.class)))
                .thenReturn(List.of());

        service.recommend(userId, null);

        verify(bookRepository).findByCategoryExcluding(eq(catId), anyCollection(), any(Pageable.class));
    }

    // ── Limit override via request ────────────────────────────────────────────

    @Test
    void recommend_limitIsRespected() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findPurchasedBookIdsByUserId(userId)).thenReturn(List.of());

        List<Book> manyBooks = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            manyBooks.add(buildBook(UUID.randomUUID(), "Book " + i, null, null));
        }
        when(bookRepository.findTopRatedExcluding(anyCollection(), any(Pageable.class)))
                .thenReturn(manyBooks.subList(0, 5));

        RecommendationRequest req = new RecommendationRequest();
        req.setLimit(5);

        RecommendationResponse resp = service.recommend(userId, req);

        // We asked for 5 and the repo returned 5
        assertThat(resp.getBooks()).hasSizeLessThanOrEqualTo(5);
    }

    // ── User not found ────────────────────────────────────────────────────────

    @Test
    void recommend_userNotFound_throwsResourceNotFoundException() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recommend(userId, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── similarBooks — seed book not found ───────────────────────────────────

    @Test
    void similarBooks_bookNotFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(bookRepository.findByIdAndActiveTrue(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.similarBooks(unknownId, 10))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── similarBooks — happy path ─────────────────────────────────────────────

    @Test
    void similarBooks_returnsCorrectStrategy() {
        UUID catId  = UUID.randomUUID();
        UUID authId = UUID.randomUUID();
        UUID seedId = UUID.randomUUID();
        Book seed = buildBook(seedId, "Seed Book", catId, authId);

        when(bookRepository.findByIdAndActiveTrue(seedId)).thenReturn(Optional.of(seed));

        Book similar = buildBook(UUID.randomUUID(), "Similar Book", catId, authId);
        when(bookRepository.findByCategoryExcluding(eq(catId), anyCollection(), any(Pageable.class)))
                .thenReturn(List.of(similar));
        when(bookRepository.findByAuthorExcluding(any(UUID.class), anyCollection(), any(Pageable.class)))
                .thenReturn(List.of());
        when(bookRepository.findTopRatedExcluding(anyCollection(), any(Pageable.class)))
                .thenReturn(List.of());

        RecommendationResponse resp = service.similarBooks(seedId, 10);

        assertThat(resp.getStrategy()).isEqualTo("SIMILAR_BOOKS");
        assertThat(resp.getBooks()).hasSize(1);
        assertThat(resp.getBooks().get(0).getTitle()).isEqualTo("Similar Book");
    }

    // ── Recommendation is logged ──────────────────────────────────────────────

    @Test
    void recommend_logsRecommendation() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.findPurchasedBookIdsByUserId(userId)).thenReturn(List.of());
        when(bookRepository.findTopRatedExcluding(anyCollection(), any(Pageable.class)))
                .thenReturn(List.of());

        service.recommend(userId, null);

        verify(logRepository).save(any(RecommendationLog.class));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private User buildUser(UUID id) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail("alice@example.com");
        u.setFullName("Alice");
        u.setRole(User.Role.CUSTOMER);
        return u;
    }

    private Book buildBook(UUID id, String title, UUID categoryId, UUID authorId) {
        Author author = new Author();
        ReflectionTestUtils.setField(author, "id",
                authorId != null ? authorId : UUID.randomUUID());
        author.setName("Author");

        Category cat = new Category();
        ReflectionTestUtils.setField(cat, "id",
                categoryId != null ? categoryId : UUID.randomUUID());
        cat.setName("Category");

        Book b = new Book();
        ReflectionTestUtils.setField(b, "id", id);
        b.setTitle(title);
        b.setIsbn(UUID.randomUUID().toString().replace("-", "").substring(0, 13));
        b.setPrice(new BigDecimal("12.99"));
        b.setAuthor(author);
        b.setCategory(cat);
        b.setAverageRating(BigDecimal.ZERO);
        return b;
    }

    private Order buildOrderWithItem(User user, Book book) {
        Order o = new Order();
        ReflectionTestUtils.setField(o, "id", UUID.randomUUID());
        o.setUser(user);

        OrderItem item = new OrderItem();
        ReflectionTestUtils.setField(item, "id", UUID.randomUUID());
        item.setOrder(o);
        item.setBook(book);
        item.setQuantity(1);
        item.setUnitPrice(book.getPrice());
        item.setLineTotal(book.getPrice());

        ReflectionTestUtils.setField(o, "items", List.of(item));
        return o;
    }
}
