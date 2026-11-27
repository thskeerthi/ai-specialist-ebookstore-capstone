package com.ebookstore.catalog.category;

import jakarta.persistence.*;

import java.util.UUID;

/**
 * JPA entity for the {@code categories} table.
 *
 * <p>Categories provide hierarchical grouping for books (e.g. "Classic Fiction",
 * "Science Fiction"). Each book belongs to exactly one category.
 */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                      { return id; }
    public String getName()                  { return name; }
    public void setName(String name)         { this.name = name; }
    public String getDescription()           { return description; }
    public void setDescription(String d)     { this.description = d; }
}
