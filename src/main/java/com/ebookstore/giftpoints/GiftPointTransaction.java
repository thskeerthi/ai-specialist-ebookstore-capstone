package com.ebookstore.giftpoints;

import com.ebookstore.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code gift_point_transactions} table.
 *
 * <p>Every point movement (earn, redeem, refund, adjustment) writes an
 * immutable row here. The balance on {@link User#getGiftPointsBalance()}
 * is kept in sync transactionally.
 *
 * <p>Positive {@code points} = credit. Negative {@code points} = debit.
 */
@Entity
@Table(name = "gift_point_transactions")
public class GiftPointTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Nullable — set when the transaction is associated with an order. */
    @Column(name = "order_id")
    private UUID orderId;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private TransactionType type;

    /** Positive = credit, negative = debit. */
    @Column(nullable = false)
    private int points;

    @Column(length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                                   { return id; }
    public User getUser()                                 { return user; }
    public void setUser(User user)                        { this.user = user; }
    public UUID getOrderId()                              { return orderId; }
    public void setOrderId(UUID orderId)                  { this.orderId = orderId; }
    public TransactionType getType()                      { return type; }
    public void setType(TransactionType type)             { this.type = type; }
    public int getPoints()                                { return points; }
    public void setPoints(int points)                     { this.points = points; }
    public String getDescription()                        { return description; }
    public void setDescription(String d)                  { this.description = d; }
    public Instant getCreatedAt()                         { return createdAt; }

    public enum TransactionType { EARNED, REDEEMED, REFUNDED, ADJUSTMENT }
}
