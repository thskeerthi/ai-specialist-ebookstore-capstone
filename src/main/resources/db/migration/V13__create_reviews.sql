-- V13: Create reviews table
-- One review per user per book (UNIQUE constraint)
-- rating must be between 1 and 5

CREATE TABLE reviews (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL REFERENCES users(id),
    book_id    UUID        NOT NULL REFERENCES books(id),
    rating     SMALLINT    NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment    TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, book_id)
);

CREATE INDEX idx_reviews_book_id ON reviews (book_id);
