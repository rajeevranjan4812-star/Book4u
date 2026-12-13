-- =====================================================================
-- Book4u - Read-Only Database Schema & Integrity Validation Script
-- Engine: MySQL 8.x
-- Purpose: Audits schema completeness, zero-commerce compliance,
--          foreign keys, indexes, and relational data integrity.
-- =====================================================================

USE book_exchange_db;

-- 1. Verify all 5 required tables exist
SELECT table_name, engine, table_collation
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name IN ('students', 'books', 'exchange_requests', 'exchanges', 'reviews')
ORDER BY table_name;

-- 2. Verify zero commercial/payment columns exist in books or exchanges
SELECT table_name, column_name
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name IN ('books', 'exchange_requests', 'exchanges')
  AND LOWER(column_name) IN ('price', 'cost', 'amount', 'currency', 'payment_status', 'sale_price');

-- 3. Verify foreign key constraints are active
SELECT table_name, constraint_name, referenced_table_name
FROM information_schema.key_column_usage
WHERE table_schema = DATABASE()
  AND referenced_table_name IS NOT NULL
ORDER BY table_name, constraint_name;

-- 4. Verify zero self-requests exist
SELECT COUNT(*) AS self_request_violations
FROM exchange_requests
WHERE requester_id = owner_id;

-- 5. Verify LENDING books have positive max duration
SELECT COUNT(*) AS invalid_lending_books
FROM books
WHERE sharing_mode = 'LENDING'
  AND (lending_max_duration_days IS NULL OR lending_max_duration_days <= 0);

-- 6. Verify SWAP requests include an offered_book_id
SELECT COUNT(*) AS swap_requests_missing_offered_book
FROM exchange_requests
WHERE exchange_mode = 'SWAP'
  AND offered_book_id IS NULL;

-- 7. Verify all reviews have ratings within [1, 5] and reviewer != reviewee
SELECT COUNT(*) AS invalid_reviews
FROM reviews
WHERE rating < 1 OR rating > 5 OR reviewer_id = reviewee_id;

-- 8. Summary row counts per table
SELECT 'students' AS table_name, COUNT(*) AS row_count FROM students
UNION ALL
SELECT 'books', COUNT(*) FROM books
UNION ALL
SELECT 'exchange_requests', COUNT(*) FROM exchange_requests
UNION ALL
SELECT 'exchanges', COUNT(*) FROM exchanges
UNION ALL
SELECT 'reviews', COUNT(*) FROM reviews;
