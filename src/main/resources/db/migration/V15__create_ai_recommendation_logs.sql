-- V15: Create ai_recommendation_logs table
-- recommended_book_ids is a PostgreSQL UUID array

CREATE TABLE ai_recommendation_logs (
    id                    UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id               UUID        REFERENCES users(id),
    query_text            TEXT,
    recommended_book_ids  UUID[],
    model_used            VARCHAR(100),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ai_recommendation_logs_user_id ON ai_recommendation_logs (user_id);
