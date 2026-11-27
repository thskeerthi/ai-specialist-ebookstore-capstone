package com.ebookstore.review.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for submitting or updating a review.
 */
@Schema(description = "Submit or update a review")
public class ReviewRequest {

    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must not exceed 5")
    @Schema(description = "Star rating (1–5)", example = "4")
    private Short rating;

    @Schema(description = "Optional comment", nullable = true)
    private String comment;

    public Short  getRating()             { return rating; }
    public void   setRating(Short r)      { this.rating = r; }
    public String getComment()            { return comment; }
    public void   setComment(String c)    { this.comment = c; }
}
