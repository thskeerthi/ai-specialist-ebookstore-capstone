package com.ebookstore.recommendation;

import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.recommendation.dto.RecommendationRequest;
import com.ebookstore.recommendation.dto.RecommendationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
 * </ul>
 */
@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI Recommendations", description = "AI-powered personalised book recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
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
}
