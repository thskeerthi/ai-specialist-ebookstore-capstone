package com.ebookstore.payment;

import com.ebookstore.order.PaymentMethod;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code payment_transactions} table.
 *
 * <p>Every charge and refund writes an immutable row here.
 * This provides a full audit trail of payment activity per order.
 */
@Entity
@Table(name = "payment_transactions")
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    /** CHARGE or REFUND. */
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private TransactionType type;

    @Column(name = "payment_method", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /** PENDING, SUCCESS, FAILED, REFUNDED. */
    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private TransactionStatus status;

    @Column(name = "gateway_reference", length = 255)
    private String gatewayReference;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                                    { return id; }
    public UUID getOrderId()                               { return orderId; }
    public void setOrderId(UUID orderId)                   { this.orderId = orderId; }
    public TransactionType getType()                       { return type; }
    public void setType(TransactionType type)              { this.type = type; }
    public PaymentMethod getPaymentMethod()                { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod m)          { this.paymentMethod = m; }
    public BigDecimal getAmount()                          { return amount; }
    public void setAmount(BigDecimal amount)               { this.amount = amount; }
    public TransactionStatus getStatus()                   { return status; }
    public void setStatus(TransactionStatus status)        { this.status = status; }
    public String getGatewayReference()                    { return gatewayReference; }
    public void setGatewayReference(String ref)            { this.gatewayReference = ref; }
    public String getFailureReason()                       { return failureReason; }
    public void setFailureReason(String reason)            { this.failureReason = reason; }
    public Instant getCreatedAt()                          { return createdAt; }

    // ── Enums ─────────────────────────────────────────────────────────────────

    public enum TransactionType   { CHARGE, REFUND }
    public enum TransactionStatus { PENDING, SUCCESS, FAILED, REFUNDED }
}
