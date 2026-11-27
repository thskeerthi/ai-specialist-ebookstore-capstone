package com.ebookstore.catalog.category.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating or updating a category (admin-only).
 */
@Schema(description = "Create or update a category")
public class CategoryRequest {

    @NotBlank(message = "Category name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    @Schema(description = "Category name", example = "Science Fiction")
    private String name;

    @Schema(description = "Category description", nullable = true)
    private String description;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getName()                   { return name; }
    public void setName(String name)          { this.name = name; }
    public String getDescription()            { return description; }
    public void setDescription(String d)      { this.description = d; }
}
