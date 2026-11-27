-- V6: Create books table
-- average_rating and review_count are denormalized aggregates updated by the review service

CREATE TABLE books (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    title             VARCHAR(500) NOT NULL,
    isbn              VARCHAR(20)  NOT NULL UNIQUE,
    description       TEXT,
    price             NUMERIC(10,2) NOT NULL CHECK (price > 0),
    pages             INTEGER,
    language          VARCHAR(50)  DEFAULT 'English',
    published_date    DATE,
    cover_image_url   TEXT,
    download_file_url TEXT,
    average_rating    NUMERIC(3,2) NOT NULL DEFAULT 0.00,
    review_count      INTEGER      NOT NULL DEFAULT 0,
    author_id         UUID         NOT NULL REFERENCES authors(id),
    category_id       UUID         NOT NULL REFERENCES categories(id),
    active            BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_books_isbn        ON books (isbn);
CREATE INDEX idx_books_author_id   ON books (author_id);
CREATE INDEX idx_books_category_id ON books (category_id);
CREATE INDEX idx_books_active      ON books (active);
