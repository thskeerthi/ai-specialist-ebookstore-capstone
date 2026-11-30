package com.ebookstore.recommendation;

import com.ebookstore.catalog.book.BookService;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.recommendation.dto.RecommendationRequest;
import com.ebookstore.recommendation.dto.RecommendationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * AI-powered recommendation endpoints.
 *
 * <ul>
 *   <li>GET  /api/ai/recommendations          — authenticated; personalised for the caller</li>
 *   <li>POST /api/ai/recommendations          — authenticated; personalised with optional hint</li>
 *   <li>GET  /api/ai/similar/{bookId}         — public; books similar to a given seed book</li>
 *   <li>POST /api/ai/search                   — public; full-text search, returns RecommendationResponse</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI Recommendations", description = "AI-powered personalised book recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final BookService           bookService;

    public RecommendationController(RecommendationService recommendationService,
                                    BookService bookService) {
        this.recommendationService = recommendationService;
        this.bookService           = bookService;
    }

    // ── Personalised (authenticated) ─────────────────────────────────────────

    /**
     * Returns up to 10 personalised recommendations based on the caller's
     * purchase history. No request body needed.
     */
    @GetMapping("/recommendations")
    @Operation(
            summary  = "Get personalised book recommendations (authenticated)",
            description = "Analyses the caller's order history to suggest books by preferred " +
                          "category and author. Falls back to top-rated books for new users.",
            security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<RecommendationResponse> getRecommendations() {
        UUID userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(
                recommendationService.recommend(userId, null));
    }

    /**
     * Same as the GET variant but accepts an optional hint and limit override.
     */
    @PostMapping("/recommendations")
    @Operation(
            summary  = "Get personalised recommendations with optional hint",
            description = "Accepts an optional free-text hint (e.g. 'mystery novels') and " +
                          "a limit override (default 10, max 50). " +
                          "Uses purchase history as the primary signal.",
            security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<RecommendationResponse> postRecommendations(
            @Valid @RequestBody(required = false) RecommendationRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(
                recommendationService.recommend(userId, request));
    }

    // ── Public search ─────────────────────────────────────────────────────────

    /**
     * Full-text search exposed through the AI endpoint (permitted in SecurityConfig).
     * Wraps the catalog search result in a RecommendationResponse for a uniform shape.
     * Public — no authentication required. (F-05)
     */
    @PostMapping("/search")
    @Operation(
            summary  = "Full-text book search (public AI endpoint)",
            description = "Accepts a JSON body with a 'query' string. " +
                          "Returns matching books in a RecommendationResponse envelope " +
                          "with strategy = 'SEARCH'.")
    public ResponseEntity<RecommendationResponse> search(
            @Valid @RequestBody SearchRequest request,
            @Parameter(description = "Page index (0-based)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (1–50)")
            @RequestParam(defaultValue = "10") int size) {

        int clampedSize = Math.min(Math.max(size, 1), 50);
        PagedResponse<BookSummaryResponse> results =
                bookService.search(request.getQuery(), PageRequest.of(page, clampedSize));

        return ResponseEntity.ok(new RecommendationResponse(
                results.getContent(),
                "SEARCH",
                "Search results for: " + request.getQuery()));
    }

    // ── Public similar-books ──────────────────────────────────────────────────

    /**
     * Returns books similar to the given seed book (same category and author).
     * Public — no authentication required.
     */
    @GetMapping("/similar/{bookId}")
    @Operation(
            summary  = "Get books similar to a given book (public)",
            description = "Returns active books from the same category and author as the " +
                          "seed book, ordered by average rating. Useful on book detail pages.")
    public ResponseEntity<RecommendationResponse> getSimilarBooks(
            @Parameter(description = "UUID of the seed book") @PathVariable UUID bookId,
            @Parameter(description = "Number of results (1–50, default 10)")
            @RequestParam(defaultValue = "10") int limit) {
        int clampedLimit = Math.min(Math.max(limit, 1), 50);
        return ResponseEntity.ok(
                recommendationService.similarBooks(bookId, clampedLimit));
    }
    // ── Nested request DTO ────────────────────────────────────────────────────

    /** Request body for POST /api/ai/search */
    public static class SearchRequest {
        @NotBlank(message = "query must not be blank")
        private String query;
        public String getQuery()          { return query; }
        public void   setQuery(String q)  { this.query = q; }
    }
}
