-- V8: Create carts and cart_items tables
-- One cart per user (UNIQUE on user_id).
-- One line item per book per cart (UNIQUE on cart_id, book_id).

CREATE TABLE carts (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE cart_items (
    id       UUID    PRIMARY KEY DEFAULT gen_random_uuid(),
    cart_id  UUID    NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    book_id  UUID    NOT NULL REFERENCES books(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    UNIQUE (cart_id, book_id)
);
