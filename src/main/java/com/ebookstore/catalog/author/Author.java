package com.ebookstore.catalog.author;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code authors} table.
 *
 * <p>An author is the primary creator associated with one or more books.
 * The design specifies a single-author-per-book relationship (§9 assumption 3).
 */
@Entity
@Table(name = "authors")
public class Author {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(length = 100)
    private String nationality;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // ── Lifecycle hooks ───────────────────────────────────────────────────────

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                       { return id; }
    public String getName()                   { return name; }
    public void setName(String name)          { this.name = name; }
    public String getBio()                    { return bio; }
    public void setBio(String bio)            { this.bio = bio; }
    public String getNationality()            { return nationality; }
    public void setNationality(String n)      { this.nationality = n; }
    public Instant getCreatedAt()             { return createdAt; }
}
