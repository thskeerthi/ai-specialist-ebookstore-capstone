package com.ebookstore.catalog.book;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.category.Category;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * JPA entity for the {@code books} table.
 *
 * <p>Each book has exactly one author and one category (§9 assumption 3).
 * {@code averageRating} and {@code reviewCount} are denormalized fields
 * maintained by the review service.
 */
@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(nullable = false, unique = true, length = 20)
    private String isbn;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column
    private Integer pages;

    @Column(length = 50)
    private String language = "English";

    @Column(name = "published_date")
    private LocalDate publishedDate;

    @Column(name = "cover_image_url", columnDefinition = "TEXT")
    private String coverImageUrl;

    @Column(name = "download_file_url", columnDefinition = "TEXT")
    private String downloadFileUrl;

    /** Denormalized average rating — updated by ReviewService. */
    @Column(name = "average_rating", nullable = false, precision = 3, scale = 2)
    private BigDecimal averageRating = BigDecimal.ZERO;

    /** Denormalized review count — updated by ReviewService. */
    @Column(name = "review_count", nullable = false)
    private int reviewCount = 0;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private Author author;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ── Lifecycle hooks ───────────────────────────────────────────────────────

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                              { return id; }
    public String getTitle()                         { return title; }
    public void setTitle(String title)               { this.title = title; }
    public String getIsbn()                          { return isbn; }
    public void setIsbn(String isbn)                 { this.isbn = isbn; }
    public String getDescription()                   { return description; }
    public void setDescription(String d)             { this.description = d; }
    public BigDecimal getPrice()                     { return price; }
    public void setPrice(BigDecimal price)           { this.price = price; }
    public Integer getPages()                        { return pages; }
    public void setPages(Integer pages)              { this.pages = pages; }
    public String getLanguage()                      { return language; }
    public void setLanguage(String language)         { this.language = language; }
    public LocalDate getPublishedDate()              { return publishedDate; }
    public void setPublishedDate(LocalDate d)        { this.publishedDate = d; }
    public String getCoverImageUrl()                 { return coverImageUrl; }
    public void setCoverImageUrl(String url)         { this.coverImageUrl = url; }
    public String getDownloadFileUrl()               { return downloadFileUrl; }
    public void setDownloadFileUrl(String url)       { this.downloadFileUrl = url; }
    public BigDecimal getAverageRating()             { return averageRating; }
    public void setAverageRating(BigDecimal r)       { this.averageRating = r; }
    public int getReviewCount()                      { return reviewCount; }
    public void setReviewCount(int count)            { this.reviewCount = count; }
    public Author getAuthor()                        { return author; }
    public void setAuthor(Author author)             { this.author = author; }
    public Category getCategory()                    { return category; }
    public void setCategory(Category category)       { this.category = category; }
    public boolean isActive()                        { return active; }
    public void setActive(boolean active)            { this.active = active; }
    public Instant getCreatedAt()                    { return createdAt; }
    public Instant getUpdatedAt()                    { return updatedAt; }
}
