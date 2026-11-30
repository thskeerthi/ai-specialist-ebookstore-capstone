-- V19: Remove the hardcoded admin user row that was inserted by V16.
--
-- The BCrypt hash of "Admin@1234" that V16 embedded has been flagged as a
-- hardcoded secret by the IBM Block Secrets scanner.  The admin account is
-- now created at application startup by AdminBootstrapService, which reads
-- the administrator email and password from the ADMIN_EMAIL and ADMIN_PASSWORD
-- environment variables and stores only the BCrypt hash.  No plaintext
-- password ever persists in the database or in any migration file.
--
-- This migration is idempotent: if the row was already removed (or the email
-- has been changed), the DELETE simply affects 0 rows.

DELETE FROM users WHERE email = 'admin@ebookstore.com';
