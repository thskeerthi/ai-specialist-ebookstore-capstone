package com.ebookstore.recommendation.dto;

import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Response envelope returned by the recommendation endpoints.
 *
 * <p>{@code strategy} describes the algorithm used so callers can understand
 * whether results are personalised or fallback.
 */
@Schema(description = "AI-powered book recommendations")
public class RecommendationResponse {

    @Schema(description = "Recommended books")
    private final List<BookSummaryResponse> books;

    @Schema(description = "Strategy used to generate recommendations",
            example = "PERSONALISED",
            allowableValues = {"PERSONALISED", "SIMILAR_BOOKS", "POPULAR"})
    private final String strategy;

    @Schema(description = "Human-readable explanation of why these books were recommended")
    private final String reason;

    public RecommendationResponse(List<BookSummaryResponse> books, String strategy, String reason) {
        this.books    = books;
        this.strategy = strategy;
        this.reason   = reason;
    }

    public List<BookSummaryResponse> getBooks()  { return books; }
    public String getStrategy()                   { return strategy; }
    public String getReason()                     { return reason; }
}
