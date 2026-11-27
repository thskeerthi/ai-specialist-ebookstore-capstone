package com.ebookstore.catalog.book.dto;

import com.ebookstore.catalog.book.Book;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Lightweight book summary returned in paginated list responses.
 * Excludes description and large fields to keep the payload small.
 */
@Schema(description = "Book summary for list views")
public class BookSummaryResponse {

    @Schema(description = "Unique book identifier")
    private final UUID id;

    @Schema(description = "Book title")
    private final String title;

    @Schema(description = "ISBN-13")
    private final String isbn;

    @Schema(description = "Retail price in USD")
    private final BigDecimal price;

    @Schema(description = "Language")
    private final String language;

    @Schema(description = "Original publication date", nullable = true)
    private final LocalDate publishedDate;

    @Schema(description = "Cover image URL", nullable = true)
    private final String coverImageUrl;

    @Schema(description = "Average star rating (1–5)")
    private final BigDecimal averageRating;

    @Schema(description = "Number of reviews")
    private final int reviewCount;

    @Schema(description = "Author name")
    private final String authorName;

    @Schema(description = "Category name")
    private final String categoryName;

    public BookSummaryResponse(Book book) {
        this.id            = book.getId();
        this.title         = book.getTitle();
        this.isbn          = book.getIsbn();
        this.price         = book.getPrice();
        this.language      = book.getLanguage();
        this.publishedDate = book.getPublishedDate();
        this.coverImageUrl = book.getCoverImageUrl();
        this.averageRating = book.getAverageRating();
        this.reviewCount   = book.getReviewCount();
        this.authorName    = book.getAuthor().getName();
        this.categoryName  = book.getCategory().getName();
    }

    public UUID getId()                     { return id; }
    public String getTitle()               { return title; }
    public String getIsbn()                { return isbn; }
    public BigDecimal getPrice()           { return price; }
    public String getLanguage()            { return language; }
    public LocalDate getPublishedDate()    { return publishedDate; }
    public String getCoverImageUrl()       { return coverImageUrl; }
    public BigDecimal getAverageRating()   { return averageRating; }
    public int getReviewCount()            { return reviewCount; }
    public String getAuthorName()          { return authorName; }
    public String getCategoryName()        { return categoryName; }
}
