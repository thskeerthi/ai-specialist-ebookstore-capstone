package com.ebookstore.order.dto;

import com.ebookstore.order.Order;
import com.ebookstore.order.OrderStatus;
import com.ebookstore.order.PaymentMethod;
import com.ebookstore.order.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Full order detail response including line items.
 */
@Schema(description = "Full order detail")
public class OrderResponse {

    private final UUID               id;
    private final OrderStatus        status;
    private final BigDecimal         subtotal;
    private final int                giftPointsUsed;
    private final BigDecimal         giftPointsDiscount;
    private final BigDecimal         totalAmount;
    private final PaymentMethod      paymentMethod;
    private final PaymentStatus      paymentStatus;
    private final String             paymentReference;
    private final Instant            cancellationDeadline;
    private final Instant            cancelledAt;
    private final String             cancellationReason;
    private final Instant            orderedAt;
    private final List<OrderItemResponse> items;

    public OrderResponse(Order order) {
        this.id                   = order.getId();
        this.status               = order.getStatus();
        this.subtotal             = order.getSubtotal();
        this.giftPointsUsed       = order.getGiftPointsUsed();
        this.giftPointsDiscount   = order.getGiftPointsDiscount();
        this.totalAmount          = order.getTotalAmount();
        this.paymentMethod        = order.getPaymentMethod();
        this.paymentStatus        = order.getPaymentStatus();
        this.paymentReference     = order.getPaymentReference();
        this.cancellationDeadline = order.getCancellationDeadline();
        this.cancelledAt          = order.getCancelledAt();
        this.cancellationReason   = order.getCancellationReason();
        this.orderedAt            = order.getOrderedAt();
        this.items = order.getItems().stream()
                .map(OrderItemResponse::new)
                .toList();
    }

    public UUID               getId()                    { return id; }
    public OrderStatus        getStatus()                { return status; }
    public BigDecimal         getSubtotal()              { return subtotal; }
    public int                getGiftPointsUsed()        { return giftPointsUsed; }
    public BigDecimal         getGiftPointsDiscount()    { return giftPointsDiscount; }
    public BigDecimal         getTotalAmount()           { return totalAmount; }
    public PaymentMethod      getPaymentMethod()         { return paymentMethod; }
    public PaymentStatus      getPaymentStatus()         { return paymentStatus; }
    public String             getPaymentReference()      { return paymentReference; }
    public Instant            getCancellationDeadline()  { return cancellationDeadline; }
    public Instant            getCancelledAt()           { return cancelledAt; }
    public String             getCancellationReason()    { return cancellationReason; }
    public Instant            getOrderedAt()             { return orderedAt; }
    public List<OrderItemResponse> getItems()            { return items; }
}
