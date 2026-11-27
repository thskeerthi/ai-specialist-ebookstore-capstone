-- V12: Create gift_point_transactions table (immutable ledger)
-- type values: EARNED | REDEEMED | REFUNDED | ADJUSTMENT
-- points: positive = credit, negative = debit

CREATE TABLE gift_point_transactions (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES users(id),
    order_id    UUID        REFERENCES orders(id),
    type        VARCHAR(20) NOT NULL,
    points      INTEGER     NOT NULL,
    description VARCHAR(255),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_gift_point_transactions_user_id ON gift_point_transactions (user_id);
