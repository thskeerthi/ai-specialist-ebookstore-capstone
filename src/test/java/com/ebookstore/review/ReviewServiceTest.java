package com.ebookstore.review;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.review.dto.ReviewRequest;
import com.ebookstore.review.dto.ReviewResponse;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReviewService}.
 */
@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock private ReviewRepository reviewRepository;
    @Mock private BookRepository   bookRepository;
    @Mock private UserRepository   userRepository;

    @InjectMocks
    private ReviewService reviewService;

    private UUID userId;
    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user   = buildUser(userId);
        book   = buildBook();
    }

    // ── submitReview ──────────────────────────────────────────────────────────

    @Test
    void submitReview_success_returnsReviewResponse() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(bookRepository.findByIdAndActiveTrue(book.getId())).thenReturn(Optional.of(book));
            when(reviewRepository.existsByUserIdAndBookId(userId, book.getId())).thenReturn(false);
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(reviewRepository.save(any())).thenAnswer(inv -> {
                Review r = inv.getArgument(0);
                ReflectionTestUtils.setField(r, "id", UUID.randomUUID());
                return r;
            });
            when(reviewRepository.computeAverageRating(book.getId())).thenReturn(4.0);
            when(reviewRepository.countByBookId(book.getId())).thenReturn(1);
            when(bookRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            ReviewRequest req = new ReviewRequest();
            req.setRating((short) 4);
            req.setComment("Great read!");

            ReviewResponse result = reviewService.submitReview(book.getId(), req);

            assertThat(result.getRating()).isEqualTo((short) 4);
            assertThat(result.getComment()).isEqualTo("Great read!");
            verify(bookRepository).save(book);
        }
    }

    @Test
    void submitReview_duplicate_throwsBusinessRuleException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(bookRepository.findByIdAndActiveTrue(book.getId())).thenReturn(Optional.of(book));
            when(reviewRepository.existsByUserIdAndBookId(userId, book.getId())).thenReturn(true);

            ReviewRequest req = new ReviewRequest();
            req.setRating((short) 3);

            assertThatThrownBy(() -> reviewService.submitReview(book.getId(), req))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("already reviewed");
        }
    }

    // ── updateReview ──────────────────────────────────────────────────────────

    @Test
    void updateReview_ownReview_updatesAndRecalculates() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Review review = buildReview(user, book, (short) 3);
            when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));
            when(reviewRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(reviewRepository.computeAverageRating(book.getId())).thenReturn(5.0);
            when(reviewRepository.countByBookId(book.getId())).thenReturn(1);
            when(bookRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            ReviewRequest req = new ReviewRequest();
            req.setRating((short) 5);

            ReviewResponse result = reviewService.updateReview(review.getId(), req);

            assertThat(result.getRating()).isEqualTo((short) 5);
        }
    }

    @Test
    void updateReview_otherUsersReview_throwsAccessDeniedException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(UUID.randomUUID()); // different user
            Review review = buildReview(user, book, (short) 3);
            when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));

            assertThatThrownBy(() -> reviewService.updateReview(review.getId(), new ReviewRequest()))
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    // ── deleteReview ──────────────────────────────────────────────────────────

    @Test
    void deleteReview_ownReview_deletesAndUpdatesBook() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Review review = buildReview(user, book, (short) 4);
            when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));
            when(reviewRepository.computeAverageRating(book.getId())).thenReturn(0.0);
            when(reviewRepository.countByBookId(book.getId())).thenReturn(0);
            when(bookRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            reviewService.deleteReview(review.getId());

            verify(reviewRepository).delete(review);
            assertThat(book.getReviewCount()).isEqualTo(0);
        }
    }

    @Test
    void deleteReview_otherUsersReview_throwsAccessDeniedException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(UUID.randomUUID());
            Review review = buildReview(user, book, (short) 4);
            when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));

            assertThatThrownBy(() -> reviewService.deleteReview(review.getId()))
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    // ── getReviewsForBook ─────────────────────────────────────────────────────

    @Test
    void getReviewsForBook_bookNotFound_throwsResourceNotFoundException() {
        when(bookRepository.existsById(any())).thenReturn(false);

        assertThatThrownBy(() -> reviewService.getReviewsForBook(UUID.randomUUID(),
                org.springframework.data.domain.PageRequest.of(0, 10)))
                .isInstanceOf(ResourceNotFoundException.class);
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

    private Book buildBook() {
        Author author = new Author();
        ReflectionTestUtils.setField(author, "id", UUID.randomUUID());
        author.setName("Author");
        Category cat = new Category();
        ReflectionTestUtils.setField(cat, "id", UUID.randomUUID());
        cat.setName("Cat");
        Book b = new Book();
        ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
        b.setTitle("Test Book");
        b.setIsbn("9780000000001");
        b.setPrice(new BigDecimal("10.00"));
        b.setAuthor(author);
        b.setCategory(cat);
        return b;
    }

    private Review buildReview(User user, Book book, short rating) {
        Review r = new Review();
        ReflectionTestUtils.setField(r, "id", UUID.randomUUID());
        r.setUser(user);
        r.setBook(book);
        r.setRating(rating);
        return r;
    }
}
