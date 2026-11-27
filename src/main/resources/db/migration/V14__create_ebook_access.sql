-- V14: Create ebook_access table
-- Grants download rights after successful order.
-- max_downloads defaults to 5; access_expires_at null means lifetime access.

CREATE TABLE ebook_access (
    id                 UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id            UUID        NOT NULL REFERENCES users(id),
    book_id            UUID        NOT NULL REFERENCES books(id),
    order_id           UUID        NOT NULL REFERENCES orders(id),
    download_url       TEXT        NOT NULL,
    download_count     INTEGER     NOT NULL DEFAULT 0,
    max_downloads      INTEGER     NOT NULL DEFAULT 5,
    access_expires_at  TIMESTAMPTZ,
    granted_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked            BOOLEAN     NOT NULL DEFAULT FALSE,
    revoked_at         TIMESTAMPTZ
);

CREATE INDEX idx_ebook_access_user_book ON ebook_access (user_id, book_id);
CREATE INDEX idx_ebook_access_user_id   ON ebook_access (user_id);
