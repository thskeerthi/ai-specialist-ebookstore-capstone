package com.ebookstore.cart.dto;

import com.ebookstore.cart.CartItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Single line item within the cart response.
 */
@Schema(description = "Cart line item")
public class CartItemResponse {

    private final UUID       itemId;
    private final UUID       bookId;
    private final String     bookTitle;
    private final String     authorName;
    private final BigDecimal unitPrice;
    private final int        quantity;
    private final BigDecimal lineTotal;

    public CartItemResponse(CartItem item) {
        this.itemId    = item.getId();
        this.bookId    = item.getBook().getId();
        this.bookTitle = item.getBook().getTitle();
        this.authorName = item.getBook().getAuthor().getName();
        this.unitPrice = item.getBook().getPrice();
        this.quantity  = item.getQuantity();
        this.lineTotal = item.getBook().getPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()));
    }

    public UUID       getItemId()    { return itemId; }
    public UUID       getBookId()    { return bookId; }
    public String     getBookTitle() { return bookTitle; }
    public String     getAuthorName(){ return authorName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int        getQuantity()  { return quantity; }
    public BigDecimal getLineTotal() { return lineTotal; }
}
