-- =====================================================================
-- Book4u - Sample Demonstration Dataset (MySQL 8.x)
-- Purpose: Realistic, non-commercial campus dataset aligned with
--          src/main/resources/schema_init.sql (5 core tables).
-- Demo Password for all seeded student accounts: Password@123
-- =====================================================================

USE book_exchange_db;

-- Reset sample data in reverse foreign-key order (LOCAL DEMO ONLY)
DELETE FROM reviews;
DELETE FROM exchanges;
DELETE FROM exchange_requests;
DELETE FROM books;
DELETE FROM students;

ALTER TABLE students AUTO_INCREMENT = 1;
ALTER TABLE books AUTO_INCREMENT = 1;
ALTER TABLE exchange_requests AUTO_INCREMENT = 1;
ALTER TABLE exchanges AUTO_INCREMENT = 1;
ALTER TABLE reviews AUTO_INCREMENT = 1;

-- ---------------------------------------------------------------------
-- 1. SAMPLE STUDENTS (PBKDF2WithHmacSHA256 hash for 'Password@123')
-- ---------------------------------------------------------------------
INSERT INTO students (
    id, university_id, full_name, email, phone, password_hash,
    department, semester, campus_name
) VALUES
(1, 'U2023CS001', 'Aarav Sharma', 'aarav.sharma@campus.edu', '+919876543210',
 'PBKDF2:65536:0123456789abcdef0123456789abcdef:e363d54d6489d14c40c0e57fbe90e7fe6256665c2c73d3e7b7e7ad663c8256e6',
 'Computer Science', 5, 'Main Campus'),
(2, 'U2023EC015', 'Priya Patel', 'priya.patel@campus.edu', '+919876543211',
 'PBKDF2:65536:0123456789abcdef0123456789abcdef:e363d54d6489d14c40c0e57fbe90e7fe6256665c2c73d3e7b7e7ad663c8256e6',
 'Electronics & Communication', 4, 'Main Campus'),
(3, 'U2022ME042', 'Rohan Verma', 'rohan.verma@campus.edu', '+919876543212',
 'PBKDF2:65536:0123456789abcdef0123456789abcdef:e363d54d6489d14c40c0e57fbe90e7fe6256665c2c73d3e7b7e7ad663c8256e6',
 'Mechanical Engineering', 6, 'North Campus'),
(4, 'U2024IS030', 'Ananya Iyer', 'ananya.iyer@campus.edu', '+919876543213',
 'PBKDF2:65536:0123456789abcdef0123456789abcdef:e363d54d6489d14c40c0e57fbe90e7fe6256665c2c73d3e7b7e7ad663c8256e6',
 'Information Science', 3, 'South Campus');

-- ---------------------------------------------------------------------
-- 2. SAMPLE ACADEMIC TEXTBOOKS (SWAP, GIVEAWAY, LENDING)
-- ---------------------------------------------------------------------
INSERT INTO books (
    id, owner_id, title, author, isbn, edition, course_code,
    subject, condition_grade, sharing_mode, status, description,
    image_url, lending_max_duration_days, swap_preferences
) VALUES
(1, 1, 'Effective Java', 'Joshua Bloch', '9780134685991', '3rd Edition', 'CS301',
 'Java', 'LIKE_NEW', 'SWAP', 'AVAILABLE',
 'Classic Java best practices guide. Crisp copy with light pencil notes in concurrency chapter.',
 'https://covers.openlibrary.org/b/isbn/9780134685991-L.jpg', NULL,
 'Looking for Operating System Concepts or Computer Networks'),

(2, 4, 'Database System Concepts', 'Abraham Silberschatz, Henry F. Korth', '9780078022159', '7th Edition', 'CS401',
 'DBMS', 'GOOD', 'LENDING', 'AVAILABLE',
 'Standard university DBMS textbook covering SQL, normalization, and transactions.',
 'images/covers/database-system-concepts-silberschatz-7th.jpg', 30, NULL),

(3, 2, 'Introduction to Algorithms (CLRS)', 'Thomas H. Cormen, Charles E. Leiserson', '9780262033848', '3rd Edition', 'CS201',
 'DSA', 'LIKE_NEW', 'LENDING', 'AVAILABLE',
 'Hardcover edition available to borrow for midterm exam preparation.',
 'https://covers.openlibrary.org/b/isbn/9780262033848-L.jpg', 45, NULL),

(4, 3, 'Computer Networks', 'Sarika Gupta', '9789386173263', '2nd Edition', 'EC501',
 'Networks', 'GOOD', 'SWAP', 'AVAILABLE',
 'Covers OSI layers, TCP/IP, routing protocols, and socket programming.',
 'images/covers/computer-networks-gupta.jpg', NULL,
 'Interested in DBMS or Java reference books'),

(5, 1, 'Fundamentals of Database Systems', 'Ramez Elmasri, Shamkant Navathe', '9780133970777', '7th Edition', 'CS401',
 'DBMS', 'FAIR', 'GIVEAWAY', 'AVAILABLE',
 'Graduating senior gifting this copy free of cost to any junior student.',
 'https://covers.openlibrary.org/b/isbn/9780133970777-L.jpg', NULL, NULL),

(6, 2, 'DSA: Data Structures & Algorithms in C++', 'Shreyash Tripathi', '9781234567890', '1st Edition', 'CS210',
 'DSA', 'NEW', 'SWAP', 'AVAILABLE',
 'Brand new copy covering trees, graphs, and dynamic programming.',
 'images/covers/dsa-cpp-tripathi.webp', NULL,
 'Open to Computer Networks or Operating Systems');

-- ---------------------------------------------------------------------
-- 3. SAMPLE EXCHANGE REQUESTS (PENDING + ACCEPTED)
-- ---------------------------------------------------------------------
INSERT INTO exchange_requests (
    id, book_id, requester_id, owner_id, exchange_mode,
    offered_book_id, proposed_duration_days, request_message,
    status, handover_location, handover_time
) VALUES
(1, 1, 2, 1, 'SWAP', 3, NULL,
 'Hi Aarav, would love to swap my CLRS copy for your Effective Java this semester.',
 'PENDING', 'Central Library Ground Floor', '2026-12-20 14:00:00');
