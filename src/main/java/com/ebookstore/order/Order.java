package com.ebookstore.order;

import com.ebookstore.user.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JPA entity for the {@code orders} table.
 *
 * <p>The {@code billingAddressSnapshot} field stores the billing address as
 * a JSON string captured at order placement time, so it is never affected
 * by subsequent address edits (design §6.1 step 5).
 *
 * <p>The database column type is JSONB in PostgreSQL and TEXT in H2 (test).
 * We map it as {@code String} and let Jackson handle serialisation in the
 * service layer for full H2 compatibility.
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "gift_points_used", nullable = false)
    private int giftPointsUsed = 0;

    @Column(name = "gift_points_discount", nullable = false, precision = 10, scale = 2)
    private BigDecimal giftPointsDiscount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "payment_method", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;

    @Column(name = "payment_status", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(name = "payment_reference", length = 255)
    private String paymentReference;

    /**
     * JSON snapshot of the billing address at order time.
     * Stored as JSONB in PostgreSQL; mapped as TEXT in H2 for test compatibility.
     */
    @Column(name = "billing_address_snapshot", nullable = false, columnDefinition = "TEXT")
    private String billingAddressSnapshot;

    @Column(name = "cancellation_deadline", nullable = false)
    private Instant cancellationDeadline;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancellation_reason", columnDefinition = "TEXT")
    private String cancellationReason;

    @Column(name = "ordered_at", nullable = false, updatable = false)
    private Instant orderedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<OrderItem> items = new ArrayList<>();

    @PrePersist
    void prePersist() {
        orderedAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    void preUpdate() { updatedAt = Instant.now(); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID           getId()                                   { return id; }
    public User           getUser()                                 { return user; }
    public void           setUser(User user)                        { this.user = user; }
    public OrderStatus    getStatus()                               { return status; }
    public void           setStatus(OrderStatus s)                  { this.status = s; }
    public BigDecimal     getSubtotal()                             { return subtotal; }
    public void           setSubtotal(BigDecimal s)                 { this.subtotal = s; }
    public int            getGiftPointsUsed()                       { return giftPointsUsed; }
    public void           setGiftPointsUsed(int g)                  { this.giftPointsUsed = g; }
    public BigDecimal     getGiftPointsDiscount()                   { return giftPointsDiscount; }
    public void           setGiftPointsDiscount(BigDecimal d)       { this.giftPointsDiscount = d; }
    public BigDecimal     getTotalAmount()                          { return totalAmount; }
    public void           setTotalAmount(BigDecimal t)              { this.totalAmount = t; }
    public PaymentMethod  getPaymentMethod()                        { return paymentMethod; }
    public void           setPaymentMethod(PaymentMethod m)         { this.paymentMethod = m; }
    public PaymentStatus  getPaymentStatus()                        { return paymentStatus; }
    public void           setPaymentStatus(PaymentStatus s)         { this.paymentStatus = s; }
    public String         getPaymentReference()                     { return paymentReference; }
    public void           setPaymentReference(String ref)           { this.paymentReference = ref; }
    public String         getBillingAddressSnapshot()               { return billingAddressSnapshot; }
    public void           setBillingAddressSnapshot(String snap)    { this.billingAddressSnapshot = snap; }
    public Instant        getCancellationDeadline()                 { return cancellationDeadline; }
    public void           setCancellationDeadline(Instant d)        { this.cancellationDeadline = d; }
    public Instant        getCancelledAt()                          { return cancelledAt; }
    public void           setCancelledAt(Instant t)                 { this.cancelledAt = t; }
    public String         getCancellationReason()                   { return cancellationReason; }
    public void           setCancellationReason(String r)           { this.cancellationReason = r; }
    public Instant        getOrderedAt()                            { return orderedAt; }
    public Instant        getUpdatedAt()                            { return updatedAt; }
    public List<OrderItem> getItems()                               { return items; }
}
