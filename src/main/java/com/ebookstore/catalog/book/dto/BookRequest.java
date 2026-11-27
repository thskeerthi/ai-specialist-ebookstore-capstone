package com.ebookstore.catalog.book.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Request body for creating or updating a book (admin-only).
 */
@Schema(description = "Create or update a book")
public class BookRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 500, message = "Title must not exceed 500 characters")
    @Schema(description = "Book title", example = "Clean Code")
    private String title;

    @NotBlank(message = "ISBN is required")
    @Size(max = 20, message = "ISBN must not exceed 20 characters")
    @Schema(description = "ISBN-13", example = "9780132350884")
    private String isbn;

    @Size(max = 5000, message = "Description must not exceed 5000 characters")
    @Schema(description = "Description / synopsis", nullable = true)
    private String description;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    @Digits(integer = 8, fraction = 2, message = "Price must have at most 8 integer and 2 decimal digits")
    @Schema(description = "Retail price in USD", example = "29.99")
    private BigDecimal price;

    @Min(value = 1, message = "Pages must be at least 1")
    @Schema(description = "Number of pages", nullable = true)
    private Integer pages;

    @Size(max = 50, message = "Language must not exceed 50 characters")
    @Schema(description = "Language", example = "English")
    private String language;

    @Schema(description = "Original publication date", nullable = true)
    private LocalDate publishedDate;

    @Schema(description = "Cover image URL", nullable = true)
    private String coverImageUrl;

    @Schema(description = "Download file URL for ebook access", nullable = true)
    private String downloadFileUrl;

    @NotNull(message = "Author ID is required")
    @Schema(description = "Author UUID")
    private UUID authorId;

    @NotNull(message = "Category ID is required")
    @Schema(description = "Category UUID")
    private UUID categoryId;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getTitle()                           { return title; }
    public void setTitle(String title)                 { this.title = title; }
    public String getIsbn()                            { return isbn; }
    public void setIsbn(String isbn)                   { this.isbn = isbn; }
    public String getDescription()                     { return description; }
    public void setDescription(String d)               { this.description = d; }
    public BigDecimal getPrice()                       { return price; }
    public void setPrice(BigDecimal price)             { this.price = price; }
    public Integer getPages()                          { return pages; }
    public void setPages(Integer pages)                { this.pages = pages; }
    public String getLanguage()                        { return language; }
    public void setLanguage(String language)           { this.language = language; }
    public LocalDate getPublishedDate()                { return publishedDate; }
    public void setPublishedDate(LocalDate d)          { this.publishedDate = d; }
    public String getCoverImageUrl()                   { return coverImageUrl; }
    public void setCoverImageUrl(String url)           { this.coverImageUrl = url; }
    public String getDownloadFileUrl()                 { return downloadFileUrl; }
    public void setDownloadFileUrl(String url)         { this.downloadFileUrl = url; }
    public UUID getAuthorId()                          { return authorId; }
    public void setAuthorId(UUID authorId)             { this.authorId = authorId; }
    public UUID getCategoryId()                        { return categoryId; }
    public void setCategoryId(UUID categoryId)         { this.categoryId = categoryId; }
}
