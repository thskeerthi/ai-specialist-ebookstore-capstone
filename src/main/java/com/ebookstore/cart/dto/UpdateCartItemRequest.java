package com.ebookstore.cart.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;

/**
 * Request body to update a cart item's quantity.
 */
@Schema(description = "Update cart item quantity")
public class UpdateCartItemRequest {

    @Min(value = 1, message = "Quantity must be at least 1")
    @Schema(description = "New quantity", example = "2")
    private int quantity;

    public int  getQuantity()      { return quantity; }
    public void setQuantity(int q) { this.quantity = q; }
}
