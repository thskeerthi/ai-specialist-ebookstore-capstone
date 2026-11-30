-- V18: Add unique constraint on ebook_access(user_id, book_id).
--
-- F-09 fix: Without this constraint a user who buys the same book twice ends up
-- with two rows, causing findByUserIdAndBookId() to throw
-- IncorrectResultSizeDataAccessException on the second download.
--
-- EbookAccessService.grantAccess() is updated to do an upsert (update if exists,
-- insert if not) so the invariant is maintained from both sides.

ALTER TABLE ebook_access
    ADD CONSTRAINT uq_ebook_access_user_book UNIQUE (user_id, book_id);
