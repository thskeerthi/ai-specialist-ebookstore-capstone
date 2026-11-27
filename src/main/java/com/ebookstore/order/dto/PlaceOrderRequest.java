package com.ebookstore.order.dto;

import com.ebookstore.order.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request body for placing an order (§6.1 of design).
 */
@Schema(description = "Place an order from the current cart")
public class PlaceOrderRequest {

    @NotNull(message = "Payment method is required")
    @Schema(description = "Payment method", example = "CREDIT_CARD")
    private PaymentMethod paymentMethod;

    @Min(value = 0, message = "Gift points to redeem cannot be negative")
    @Schema(description = "Gift points to redeem (0 = none)", example = "0")
    private int giftPointsToRedeem = 0;

    @NotNull(message = "Billing address ID is required")
    @Schema(description = "UUID of the billing address to use")
    private UUID billingAddressId;

    public PaymentMethod getPaymentMethod()               { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod m)         { this.paymentMethod = m; }
    public int  getGiftPointsToRedeem()                   { return giftPointsToRedeem; }
    public void setGiftPointsToRedeem(int pts)            { this.giftPointsToRedeem = pts; }
    public UUID getBillingAddressId()                     { return billingAddressId; }
    public void setBillingAddressId(UUID id)              { this.billingAddressId = id; }
}
