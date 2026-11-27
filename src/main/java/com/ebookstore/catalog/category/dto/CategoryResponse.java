package com.ebookstore.catalog.category.dto;

import com.ebookstore.catalog.category.Category;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * Read-only projection of a {@link Category} returned to API consumers.
 */
@Schema(description = "Book category")
public class CategoryResponse {

    @Schema(description = "Unique category identifier")
    private final UUID id;

    @Schema(description = "Category name")
    private final String name;

    @Schema(description = "Category description", nullable = true)
    private final String description;

    public CategoryResponse(Category category) {
        this.id          = category.getId();
        this.name        = category.getName();
        this.description = category.getDescription();
    }

    public UUID getId()            { return id; }
    public String getName()        { return name; }
    public String getDescription() { return description; }
}
