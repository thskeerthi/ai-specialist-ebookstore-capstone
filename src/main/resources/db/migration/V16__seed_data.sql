-- V16: Seed data — admin user, sample authors, categories, books, inventory
-- The admin password_hash must be supplied at deploy time via the
-- ADMIN_PASSWORD_HASH environment variable (BCrypt-encoded value).
-- Example: set ADMIN_PASSWORD_HASH=$(htpasswd -bnBC 12 "" Admin@1234 | tr -d ':\n')

-- ── Admin user ────────────────────────────────────────────────
-- NOTE: replace the placeholder below with the real BCrypt hash at deploy time.
INSERT INTO users (id, email, password_hash, full_name, role, gift_points_balance)
VALUES (
    'aaaaaaaa-0000-0000-0000-000000000001',
    'admin@ebookstore.com',
    '${ADMIN_PASSWORD_HASH}',
    'Admin User',
    'ADMIN',
    0
);

-- ── Authors ───────────────────────────────────────────────────
INSERT INTO authors (id, name, bio, nationality) VALUES
    ('bbbbbbbb-0000-0000-0000-000000000001', 'Jane Austen',      'English novelist known for Pride and Prejudice.',           'British'),
    ('bbbbbbbb-0000-0000-0000-000000000002', 'George Orwell',    'Author of dystopian classics.',                            'British'),
    ('bbbbbbbb-0000-0000-0000-000000000003', 'Frank Herbert',    'Science-fiction author of the Dune series.',               'American'),
    ('bbbbbbbb-0000-0000-0000-000000000004', 'Agatha Christie',  'Queen of crime fiction.',                                  'British'),
    ('bbbbbbbb-0000-0000-0000-000000000005', 'J.R.R. Tolkien',   'Author of The Lord of the Rings.',                         'British');

-- ── Categories ────────────────────────────────────────────────
INSERT INTO categories (id, name, description) VALUES
    ('cccccccc-0000-0000-0000-000000000001', 'Classic Fiction',  'Timeless literary fiction.'),
    ('cccccccc-0000-0000-0000-000000000002', 'Dystopian',        'Dark visions of society and the future.'),
    ('cccccccc-0000-0000-0000-000000000003', 'Science Fiction',  'Speculative fiction exploring science and technology.'),
    ('cccccccc-0000-0000-0000-000000000004', 'Mystery',          'Whodunit plots and detective stories.'),
    ('cccccccc-0000-0000-0000-000000000005', 'Fantasy',          'Epic fantasy worlds and adventures.');

-- ── Books ─────────────────────────────────────────────────────
INSERT INTO books (id, title, isbn, description, price, pages, language, published_date, cover_image_url, download_file_url, author_id, category_id) VALUES
    (
        'dddddddd-0000-0000-0000-000000000001',
        'Pride and Prejudice',
        '978-0-14-143951-8',
        'A romantic novel of manners following Elizabeth Bennet.',
        9.99, 432, 'English', '1813-01-28',
        'https://example.com/covers/pride-and-prejudice.jpg',
        'https://example.com/ebooks/pride-and-prejudice.epub',
        'bbbbbbbb-0000-0000-0000-000000000001',
        'cccccccc-0000-0000-0000-000000000001'
    ),
    (
        'dddddddd-0000-0000-0000-000000000002',
        'Nineteen Eighty-Four',
        '978-0-45-152493-5',
        'A chilling portrait of a totalitarian society.',
        10.99, 328, 'English', '1949-06-08',
        'https://example.com/covers/1984.jpg',
        'https://example.com/ebooks/1984.epub',
        'bbbbbbbb-0000-0000-0000-000000000002',
        'cccccccc-0000-0000-0000-000000000002'
    ),
    (
        'dddddddd-0000-0000-0000-000000000003',
        'Dune',
        '978-0-44-101359-7',
        'Epic science fiction set on the desert planet Arrakis.',
        12.99, 896, 'English', '1965-08-01',
        'https://example.com/covers/dune.jpg',
        'https://example.com/ebooks/dune.epub',
        'bbbbbbbb-0000-0000-0000-000000000003',
        'cccccccc-0000-0000-0000-000000000003'
    ),
    (
        'dddddddd-0000-0000-0000-000000000004',
        'Murder on the Orient Express',
        '978-0-00-712502-4',
        'Hercule Poirot investigates a murder on a snowbound train.',
        8.99, 256, 'English', '1934-01-01',
        'https://example.com/covers/orient-express.jpg',
        'https://example.com/ebooks/orient-express.epub',
        'bbbbbbbb-0000-0000-0000-000000000004',
        'cccccccc-0000-0000-0000-000000000004'
    ),
    (
        'dddddddd-0000-0000-0000-000000000005',
        'The Fellowship of the Ring',
        '978-0-54-792822-7',
        'The first part of The Lord of the Rings trilogy.',
        11.99, 479, 'English', '1954-07-29',
        'https://example.com/covers/fellowship.jpg',
        'https://example.com/ebooks/fellowship.epub',
        'bbbbbbbb-0000-0000-0000-000000000005',
        'cccccccc-0000-0000-0000-000000000005'
    );

-- ── Inventory ─────────────────────────────────────────────────
INSERT INTO inventory (book_id, quantity) VALUES
    ('dddddddd-0000-0000-0000-000000000001', 100),
    ('dddddddd-0000-0000-0000-000000000002', 100),
    ('dddddddd-0000-0000-0000-000000000003', 100),
    ('dddddddd-0000-0000-0000-000000000004', 100),
    ('dddddddd-0000-0000-0000-000000000005', 100);
