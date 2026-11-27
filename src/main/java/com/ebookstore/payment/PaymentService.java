package com.ebookstore.payment;

import com.ebookstore.payment.dto.PaymentResult;
import com.ebookstore.order.PaymentMethod;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Payment service abstraction.
 *
 * <p>The default implementation is {@link MockPaymentService} which always
 * succeeds. A live gateway implementation can be substituted by providing
 * a bean that is {@code @Primary} and matches a specific Spring profile.
 */
public interface PaymentService {

    /**
     * Charges the given amount for the order using the specified payment method.
     *
     * @param orderId order UUID (used as idempotency key in real gateways)
     * @param amount  amount to charge (positive)
     * @param method  payment method
     * @return result containing gateway reference on success, failure reason on failure
     */
    PaymentResult charge(UUID orderId, BigDecimal amount, PaymentMethod method);

    /**
     * Refunds the given amount for the order.
     *
     * @param orderId order UUID
     * @param amount  amount to refund (positive)
     * @return result containing gateway reference on success, failure reason on failure
     */
    PaymentResult refund(UUID orderId, BigDecimal amount);
}
