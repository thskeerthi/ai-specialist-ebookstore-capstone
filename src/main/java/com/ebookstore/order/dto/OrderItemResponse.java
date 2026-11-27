package com.ebookstore.order.dto;

import com.ebookstore.order.OrderItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Single line item within an order response.
 */
@Schema(description = "Order line item")
public class OrderItemResponse {

    private final UUID       bookId;
    private final String     bookTitle;
    private final int        quantity;
    private final BigDecimal unitPrice;
    private final BigDecimal lineTotal;

    public OrderItemResponse(OrderItem item) {
        this.bookId    = item.getBook().getId();
        this.bookTitle = item.getBook().getTitle();
        this.quantity  = item.getQuantity();
        this.unitPrice = item.getUnitPrice();
        this.lineTotal = item.getLineTotal();
    }

    public UUID       getBookId()    { return bookId; }
    public String     getBookTitle() { return bookTitle; }
    public int        getQuantity()  { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
}
