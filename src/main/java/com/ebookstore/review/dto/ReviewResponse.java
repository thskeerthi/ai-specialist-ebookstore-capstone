package com.ebookstore.review.dto;

import com.ebookstore.review.Review;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

/**
 * Read-only projection of a {@link Review}.
 */
@Schema(description = "Review details")
public class ReviewResponse {

    private final UUID    id;
    private final UUID    bookId;
    private final UUID    userId;
    private final String  userFullName;
    private final short   rating;
    private final String  comment;
    private final Instant createdAt;

    public ReviewResponse(Review review) {
        this.id           = review.getId();
        this.bookId       = review.getBook().getId();
        this.userId       = review.getUser().getId();
        this.userFullName = review.getUser().getFullName();
        this.rating       = review.getRating();
        this.comment      = review.getComment();
        this.createdAt    = review.getCreatedAt();
    }

    public UUID    getId()           { return id; }
    public UUID    getBookId()       { return bookId; }
    public UUID    getUserId()       { return userId; }
    public String  getUserFullName() { return userFullName; }
    public short   getRating()       { return rating; }
    public String  getComment()      { return comment; }
    public Instant getCreatedAt()    { return createdAt; }
}
