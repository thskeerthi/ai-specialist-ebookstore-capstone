-- V7: Create inventory table (1:1 with books)

CREATE TABLE inventory (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    book_id    UUID        NOT NULL UNIQUE REFERENCES books(id),
    quantity   INTEGER     NOT NULL CHECK (quantity >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
