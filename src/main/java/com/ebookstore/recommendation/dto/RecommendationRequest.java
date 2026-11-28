package com.ebookstore.recommendation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Optional request body for {@code POST /api/ai/recommendations}.
 * All fields are optional — if omitted the service falls back to
 * purely order-history-based recommendations.
 */
@Schema(description = "Optional hint for personalised recommendations")
public class RecommendationRequest {

    @Size(max = 500, message = "Hint must not exceed 500 characters")
    @Schema(description = "Free-text hint, e.g. 'I like mystery novels'", nullable = true)
    private String hint;

    @Min(value = 1, message = "Limit must be at least 1")
    @Max(value = 50, message = "Limit must not exceed 50")
    @Schema(description = "Maximum number of recommendations to return (1–50, default 10)",
            example = "10")
    private Integer limit;

    public String getHint()            { return hint; }
    public void setHint(String hint)   { this.hint = hint; }
    public Integer getLimit()          { return limit; }
    public void setLimit(Integer limit){ this.limit = limit; }
}
