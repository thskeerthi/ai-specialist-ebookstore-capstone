-- V17: Alter ai_recommendation_logs to store recommended_book_ids as TEXT
-- The original V15 DDL declared the column as UUID[] (PostgreSQL array).
-- Storing as a comma-separated TEXT string is simpler and avoids JPA
-- array-type mapping complexity while keeping full auditability.

ALTER TABLE ai_recommendation_logs
    ALTER COLUMN recommended_book_ids TYPE TEXT USING array_to_string(recommended_book_ids, ',');
