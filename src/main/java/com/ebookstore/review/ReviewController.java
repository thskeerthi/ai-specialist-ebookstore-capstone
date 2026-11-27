package com.ebookstore.review;

import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.review.dto.ReviewRequest;
import com.ebookstore.review.dto.ReviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Review endpoints.
 *
 * <ul>
 *   <li>GET  /api/books/{bookId}/reviews   — public, paginated</li>
 *   <li>POST /api/books/{bookId}/reviews   — CUSTOMER, submit review</li>
 *   <li>PUT  /api/reviews/{id}             — CUSTOMER, update own review</li>
 *   <li>DELETE /api/reviews/{id}           — CUSTOMER, delete own review</li>
 * </ul>
 */
@RestController
@Tag(name = "Reviews", description = "Book reviews and ratings")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/api/books/{bookId}/reviews")
    @Operation(summary = "Paginated reviews for a book (public)")
    public ResponseEntity<PagedResponse<ReviewResponse>> getReviews(
            @Parameter(description = "Book UUID") @PathVariable UUID bookId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                reviewService.getReviewsForBook(bookId,
                        PageRequest.of(page, Math.min(size, 100))));
    }

    @PostMapping("/api/books/{bookId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit a review for a book (one per user per book)")
    public ResponseEntity<ReviewResponse> submitReview(
            @Parameter(description = "Book UUID") @PathVariable UUID bookId,
            @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.submitReview(bookId, request));
    }

    @PutMapping("/api/reviews/{id}")
    @Operation(summary = "Update your own review")
    public ResponseEntity<ReviewResponse> updateReview(
            @Parameter(description = "Review UUID") @PathVariable UUID id,
            @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(reviewService.updateReview(id, request));
    }

    @DeleteMapping("/api/reviews/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete your own review")
    public ResponseEntity<Void> deleteReview(
            @Parameter(description = "Review UUID") @PathVariable UUID id) {
        reviewService.deleteReview(id);
        return ResponseEntity.noContent().build();
    }
}
