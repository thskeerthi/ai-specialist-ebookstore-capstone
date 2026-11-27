package com.ebookstore.order.dto;

import com.ebookstore.order.Order;
import com.ebookstore.order.OrderStatus;
import com.ebookstore.order.PaymentMethod;
import com.ebookstore.order.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Lightweight order summary returned in paginated list responses.
 */
@Schema(description = "Order summary for list views")
public class OrderSummaryResponse {

    private final UUID          id;
    private final OrderStatus   status;
    private final BigDecimal    totalAmount;
    private final PaymentMethod paymentMethod;
    private final PaymentStatus paymentStatus;
    private final Instant       cancellationDeadline;
    private final Instant       orderedAt;

    public OrderSummaryResponse(Order order) {
        this.id                   = order.getId();
        this.status               = order.getStatus();
        this.totalAmount          = order.getTotalAmount();
        this.paymentMethod        = order.getPaymentMethod();
        this.paymentStatus        = order.getPaymentStatus();
        this.cancellationDeadline = order.getCancellationDeadline();
        this.orderedAt            = order.getOrderedAt();
    }

    public UUID          getId()                    { return id; }
    public OrderStatus   getStatus()                { return status; }
    public BigDecimal    getTotalAmount()           { return totalAmount; }
    public PaymentMethod getPaymentMethod()         { return paymentMethod; }
    public PaymentStatus getPaymentStatus()         { return paymentStatus; }
    public Instant       getCancellationDeadline()  { return cancellationDeadline; }
    public Instant       getOrderedAt()             { return orderedAt; }
}
