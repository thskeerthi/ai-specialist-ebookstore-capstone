-- V4: Create authors table

CREATE TABLE authors (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255) NOT NULL,
    bio         TEXT,
    nationality VARCHAR(100),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
