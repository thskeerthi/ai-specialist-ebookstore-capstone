package com.ebookstore.review;

import com.ebookstore.catalog.book.Book;
import com.ebookstore.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code reviews} table.
 *
 * <p>One review per user per book is enforced by a UNIQUE constraint on
 * {@code (user_id, book_id)}. Rating must be between 1 and 5 (checked by
 * the service layer; the DB constraint is in the migration).
 */
@Entity
@Table(name = "reviews",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "book_id"}))
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false)
    private short rating;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID   getId()                    { return id; }
    public User   getUser()                  { return user; }
    public void   setUser(User user)         { this.user = user; }
    public Book   getBook()                  { return book; }
    public void   setBook(Book book)         { this.book = book; }
    public short  getRating()                { return rating; }
    public void   setRating(short rating)    { this.rating = rating; }
    public String getComment()               { return comment; }
    public void   setComment(String comment) { this.comment = comment; }
    public Instant getCreatedAt()            { return createdAt; }
}
