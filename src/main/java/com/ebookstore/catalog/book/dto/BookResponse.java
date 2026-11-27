package com.ebookstore.catalog.book.dto;

import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.author.dto.AuthorResponse;
import com.ebookstore.catalog.category.dto.CategoryResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Full book detail response including author and category objects.
 * Returned by {@code GET /api/books/{id}} and admin endpoints.
 */
@Schema(description = "Full book details")
public class BookResponse {

    @Schema(description = "Unique book identifier")
    private final UUID id;

    @Schema(description = "Book title")
    private final String title;

    @Schema(description = "ISBN-13")
    private final String isbn;

    @Schema(description = "Description / synopsis", nullable = true)
    private final String description;

    @Schema(description = "Retail price in USD")
    private final BigDecimal price;

    @Schema(description = "Number of pages", nullable = true)
    private final Integer pages;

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

    @Schema(description = "Author details")
    private final AuthorResponse author;

    @Schema(description = "Category details")
    private final CategoryResponse category;

    @Schema(description = "Whether the book is active/visible")
    private final boolean active;

    @Schema(description = "Record creation timestamp")
    private final Instant createdAt;

    @Schema(description = "Last-updated timestamp")
    private final Instant updatedAt;

    public BookResponse(Book book) {
        this.id            = book.getId();
        this.title         = book.getTitle();
        this.isbn          = book.getIsbn();
        this.description   = book.getDescription();
        this.price         = book.getPrice();
        this.pages         = book.getPages();
        this.language      = book.getLanguage();
        this.publishedDate = book.getPublishedDate();
        this.coverImageUrl = book.getCoverImageUrl();
        this.averageRating = book.getAverageRating();
        this.reviewCount   = book.getReviewCount();
        this.author        = new AuthorResponse(book.getAuthor());
        this.category      = new CategoryResponse(book.getCategory());
        this.active        = book.isActive();
        this.createdAt     = book.getCreatedAt();
        this.updatedAt     = book.getUpdatedAt();
    }

    public UUID getId()                     { return id; }
    public String getTitle()               { return title; }
    public String getIsbn()                { return isbn; }
    public String getDescription()         { return description; }
    public BigDecimal getPrice()           { return price; }
    public Integer getPages()              { return pages; }
    public String getLanguage()            { return language; }
    public LocalDate getPublishedDate()    { return publishedDate; }
    public String getCoverImageUrl()       { return coverImageUrl; }
    public BigDecimal getAverageRating()   { return averageRating; }
    public int getReviewCount()            { return reviewCount; }
    public AuthorResponse getAuthor()      { return author; }
    public CategoryResponse getCategory()  { return category; }
    public boolean isActive()              { return active; }
    public Instant getCreatedAt()          { return createdAt; }
    public Instant getUpdatedAt()          { return updatedAt; }
}
