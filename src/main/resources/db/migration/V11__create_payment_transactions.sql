-- V11: Create payment_transactions table
-- type values: CHARGE | REFUND
-- status values: PENDING | SUCCESS | FAILED | REFUNDED

CREATE TABLE payment_transactions (
    id                UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id          UUID          NOT NULL REFERENCES orders(id),
    type              VARCHAR(20)   NOT NULL,
    payment_method    VARCHAR(50)   NOT NULL,
    amount            NUMERIC(10,2) NOT NULL,
    status            VARCHAR(30)   NOT NULL,
    gateway_reference VARCHAR(255),
    failure_reason    TEXT,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_payment_transactions_order_id ON payment_transactions (order_id);
