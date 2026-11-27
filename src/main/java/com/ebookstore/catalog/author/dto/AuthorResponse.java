package com.ebookstore.catalog.author.dto;

import com.ebookstore.catalog.author.Author;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

/**
 * Read-only projection of an {@link Author} returned to API consumers.
 */
@Schema(description = "Author details")
public class AuthorResponse {

    @Schema(description = "Unique author identifier")
    private final UUID id;

    @Schema(description = "Author's full name")
    private final String name;

    @Schema(description = "Short biography", nullable = true)
    private final String bio;

    @Schema(description = "Nationality", nullable = true)
    private final String nationality;

    @Schema(description = "Record creation timestamp")
    private final Instant createdAt;

    public AuthorResponse(Author author) {
        this.id          = author.getId();
        this.name        = author.getName();
        this.bio         = author.getBio();
        this.nationality = author.getNationality();
        this.createdAt   = author.getCreatedAt();
    }

    public UUID getId()          { return id; }
    public String getName()      { return name; }
    public String getBio()       { return bio; }
    public String getNationality() { return nationality; }
    public Instant getCreatedAt()  { return createdAt; }
}
