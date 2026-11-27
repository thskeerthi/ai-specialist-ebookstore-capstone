package com.ebookstore.cart.dto;

import com.ebookstore.cart.Cart;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Full cart response with line items and running total.
 */
@Schema(description = "Shopping cart with all line items")
public class CartResponse {

    private final UUID            cartId;
    private final List<CartItemResponse> items;
    private final BigDecimal      total;

    public CartResponse(Cart cart) {
        this.cartId = cart.getId();
        this.items  = cart.getItems().stream()
                .map(CartItemResponse::new)
                .toList();
        this.total  = this.items.stream()
                .map(CartItemResponse::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public UUID            getCartId() { return cartId; }
    public List<CartItemResponse> getItems() { return items; }
    public BigDecimal      getTotal()  { return total; }
}
