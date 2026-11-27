package com.ebookstore.giftpoints.dto;

import com.ebookstore.giftpoints.GiftPointTransaction;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

/**
 * Read-only projection of a {@link GiftPointTransaction}.
 */
@Schema(description = "Gift point transaction entry")
public class GiftPointTransactionResponse {

    private final UUID                              id;
    private final GiftPointTransaction.TransactionType type;
    private final int                               points;
    private final UUID                              orderId;
    private final String                            description;
    private final Instant                           createdAt;

    public GiftPointTransactionResponse(GiftPointTransaction tx) {
        this.id          = tx.getId();
        this.type        = tx.getType();
        this.points      = tx.getPoints();
        this.orderId     = tx.getOrderId();
        this.description = tx.getDescription();
        this.createdAt   = tx.getCreatedAt();
    }

    public UUID                                getId()          { return id; }
    public GiftPointTransaction.TransactionType getType()       { return type; }
    public int                                 getPoints()      { return points; }
    public UUID                                getOrderId()     { return orderId; }
    public String                              getDescription() { return description; }
    public Instant                             getCreatedAt()   { return createdAt; }
}
