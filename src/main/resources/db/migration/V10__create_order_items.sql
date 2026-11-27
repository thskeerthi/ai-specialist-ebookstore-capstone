-- V10: Create order_items table
-- unit_price and line_total are price snapshots captured at order placement time

CREATE TABLE order_items (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id    UUID          NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    book_id     UUID          NOT NULL REFERENCES books(id),
    quantity    INTEGER       NOT NULL,
    unit_price  NUMERIC(10,2) NOT NULL,
    line_total  NUMERIC(10,2) NOT NULL
);

CREATE INDEX idx_order_items_order_id ON order_items (order_id);
