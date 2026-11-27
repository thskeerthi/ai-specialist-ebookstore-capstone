package com.ebookstore.order;

/**
 * Payment method used when placing an order (§6.5 of design).
 */
public enum PaymentMethod {
    CREDIT_CARD,
    DEBIT_CARD,
    GIFT_POINTS,
    MIXED
}
