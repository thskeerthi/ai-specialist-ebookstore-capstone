package com.ebookstore.catalog.author.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating or updating an author (admin-only).
 */
@Schema(description = "Create or update an author")
public class AuthorRequest {

    @NotBlank(message = "Author name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    @Schema(description = "Author's full name", example = "Robert C. Martin")
    private String name;

    @Schema(description = "Short biography", nullable = true)
    private String bio;

    @Size(max = 100, message = "Nationality must not exceed 100 characters")
    @Schema(description = "Nationality", nullable = true)
    private String nationality;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getName()                   { return name; }
    public void setName(String name)          { this.name = name; }
    public String getBio()                    { return bio; }
    public void setBio(String bio)            { this.bio = bio; }
    public String getNationality()            { return nationality; }
    public void setNationality(String n)      { this.nationality = n; }
}
