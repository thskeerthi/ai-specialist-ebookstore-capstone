package com.ebookstore.cart.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request body to add a book to the cart.
 */
@Schema(description = "Add a book to the cart")
public class AddToCartRequest {

    @NotNull(message = "Book ID is required")
    @Schema(description = "Book UUID to add")
    private UUID bookId;

    @Min(value = 1, message = "Quantity must be at least 1")
    @Schema(description = "Quantity to add", example = "1")
    private int quantity = 1;

    public UUID getBookId()             { return bookId; }
    public void setBookId(UUID bookId)  { this.bookId = bookId; }
    public int  getQuantity()           { return quantity; }
    public void setQuantity(int q)      { this.quantity = q; }
}
