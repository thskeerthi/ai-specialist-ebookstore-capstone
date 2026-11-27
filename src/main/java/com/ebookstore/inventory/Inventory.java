package com.ebookstore.inventory;

import com.ebookstore.catalog.book.Book;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code inventory} table.
 *
 * <p>Tracks physical/digital stock quantity for each book. The relationship
 * is 1:1 with {@link Book}. Inventory is decremented on order placement and
 * restored on cancellation (future phases).
 */
@Entity
@Table(name = "inventory")
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id", nullable = false, unique = true)
    private Book book;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ── Lifecycle hooks ───────────────────────────────────────────────────────

    @PrePersist
    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                     { return id; }
    public Book getBook()                   { return book; }
    public void setBook(Book book)          { this.book = book; }
    public int getQuantity()                { return quantity; }
    public void setQuantity(int quantity)   { this.quantity = quantity; }
    public Instant getUpdatedAt()           { return updatedAt; }
}
