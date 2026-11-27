package com.ebookstore.review;

import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.review.dto.ReviewRequest;
import com.ebookstore.review.dto.ReviewResponse;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Business logic for customer reviews.
 *
 * <p>One review per user per book is enforced. After every write operation
 * the book's denormalized {@code averageRating} and {@code reviewCount}
 * fields are recalculated from the live data (§5.4 of design).
 */
@Service
@Transactional
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookRepository   bookRepository;
    private final UserRepository   userRepository;

    public ReviewService(ReviewRepository reviewRepository,
                         BookRepository bookRepository,
                         UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.bookRepository   = bookRepository;
        this.userRepository   = userRepository;
    }

    // ── Public read ───────────────────────────────────────────────────────────

    /**
     * Returns paginated reviews for a book (public — no auth required).
     *
     * @throws ResourceNotFoundException if the book does not exist or is inactive
     */
    @Transactional(readOnly = true)
    public PagedResponse<ReviewResponse> getReviewsForBook(UUID bookId, Pageable pageable) {
        if (!bookRepository.existsById(bookId)) {
            throw new ResourceNotFoundException("Book", "id", bookId);
        }
        return new PagedResponse<>(
                reviewRepository.findByBookIdOrderByCreatedAtDesc(bookId, pageable)
                        .map(ReviewResponse::new));
    }

    // ── Authenticated write operations ────────────────────────────────────────

    /**
     * Submits a review for the given book.
     *
     * @throws BusinessRuleException if the user has already reviewed this book
     * @throws ResourceNotFoundException if the book does not exist
     */
    public ReviewResponse submitReview(UUID bookId, ReviewRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();

        Book book = bookRepository.findByIdAndActiveTrue(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book", "id", bookId));

        if (reviewRepository.existsByUserIdAndBookId(userId, bookId)) {
            throw new BusinessRuleException("You have already reviewed this book");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Review review = new Review();
        review.setUser(user);
        review.setBook(book);
        review.setRating(request.getRating());
        review.setComment(request.getComment());
        Review saved = reviewRepository.save(review);

        updateBookRatingStats(book);
        return new ReviewResponse(saved);
    }

    /**
     * Updates the authenticated user's review.
     *
     * @throws ResourceNotFoundException if the review does not exist
     * @throws AccessDeniedException if the review belongs to a different user
     */
    public ReviewResponse updateReview(UUID reviewId, ReviewRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Review review = findReviewOrThrow(reviewId);

        if (!review.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You can only edit your own reviews");
        }

        review.setRating(request.getRating());
        review.setComment(request.getComment());
        Review saved = reviewRepository.save(review);

        updateBookRatingStats(review.getBook());
        return new ReviewResponse(saved);
    }

    /**
     * Deletes the authenticated user's review.
     *
     * @throws ResourceNotFoundException if the review does not exist
     * @throws AccessDeniedException if the review belongs to a different user
     */
    public void deleteReview(UUID reviewId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Review review = findReviewOrThrow(reviewId);

        if (!review.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You can only delete your own reviews");
        }

        Book book = review.getBook();
        reviewRepository.delete(review);
        updateBookRatingStats(book);
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private Review findReviewOrThrow(UUID reviewId) {
        return reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "id", reviewId));
    }

    /**
     * Recalculates and persists the book's average rating and review count
     * after any review write operation.
     */
    private void updateBookRatingStats(Book book) {
        double avg   = reviewRepository.computeAverageRating(book.getId());
        int    count = reviewRepository.countByBookId(book.getId());
        book.setAverageRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        book.setReviewCount(count);
        bookRepository.save(book);
    }
}
