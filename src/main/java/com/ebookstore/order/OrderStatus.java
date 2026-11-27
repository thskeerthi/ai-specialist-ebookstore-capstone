package com.ebookstore.order;

/**
 * Lifecycle status values for an {@link Order}.
 *
 * <p>Valid transitions (§6.2 of design):
 * <pre>
 *   PENDING → CONFIRMED → SHIPPED → DELIVERED
 *   PENDING → CANCELLED
 *   CONFIRMED → CANCELLED
 * </pre>
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED
}
