-- V9: Create orders table
-- status values: PENDING | CONFIRMED | SHIPPED | DELIVERED | CANCELLED
-- payment_method values: CREDIT_CARD | DEBIT_CARD | GIFT_POINTS | MIXED
-- payment_status values: PENDING | PAID | REFUNDED
-- billing_address_snapshot is a JSONB copy of the address at order time

CREATE TABLE orders (
    id                        UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                   UUID          NOT NULL REFERENCES users(id),
    status                    VARCHAR(30)   NOT NULL,
    subtotal                  NUMERIC(10,2) NOT NULL,
    gift_points_used          INTEGER       NOT NULL DEFAULT 0,
    gift_points_discount      NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    total_amount              NUMERIC(10,2) NOT NULL,
    payment_method            VARCHAR(50)   NOT NULL,
    payment_status            VARCHAR(30)   NOT NULL,
    payment_reference         VARCHAR(255),
    billing_address_snapshot  JSONB         NOT NULL,
    cancellation_deadline     TIMESTAMPTZ   NOT NULL,
    cancelled_at              TIMESTAMPTZ,
    cancellation_reason       TEXT,
    ordered_at                TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_orders_user_id    ON orders (user_id);
CREATE INDEX idx_orders_status     ON orders (status);
CREATE INDEX idx_orders_ordered_at ON orders (ordered_at);
