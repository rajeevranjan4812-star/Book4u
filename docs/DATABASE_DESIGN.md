# Book4u — Complete Database Design & Architecture

## 1. Architectural Overview

- **Database Engine:** MySQL 8.x
- **Storage Engine:** InnoDB (ACID compliant, explicit transactions, foreign key enforcement, row-level locking)
- **Character Set & Collation:** `utf8mb4` with `utf8mb4_unicode_ci` (full Unicode textbook & multilingual support)
- **Data Access Layer:** Core Java JDBC (`java.sql.PreparedStatement`) managed by [DBConnection.java](../src/main/java/com/bookexchange/config/DBConnection.java) and DAO classes in `com.bookexchange.dao`
- **Zero ORM Policy:** Pure relational JDBC architecture—no Hibernate, JPA, or Spring Data JPA
- **Zero Commerce Policy:** Strictly zero price, currency, payment, or cart columns across all tables

---

## 2. Core Business Workflows

Book4u governs three zero-cost campus peer-to-peer textbook sharing modes:

1. **SWAP:** Bilateral trade. Student A offers an `AVAILABLE` book they own for an `AVAILABLE` book listed by Student B. Upon acceptance, both books move to `RESERVED`. After dual physical handover confirmation, ownership of both books swaps atomically and both become `AVAILABLE` under their new owners (`exchanges.status = 'COMPLETED'`).
2. **GIVEAWAY:** Altruistic transfer. Student A passes a textbook to Student B at zero cost. Upon dual handover confirmation, ownership transfers to Student B and the exchange becomes `COMPLETED`.
3. **LENDING:** Temporary loan. Student A lends a textbook for a proposed duration (`1 <= proposed_duration_days <= lending_max_duration_days`). Upon dual handover confirmation, the owner retains ownership, the book becomes `ON_LOAN`, and the exchange becomes `ACTIVE` with `start_date` and `due_date`. Upon dual return confirmation, the book returns to `AVAILABLE` and the exchange becomes `RETURNED`.

---

## 3. Database Schema Dictionary (5 Core Tables)

### Table 1: `students`
Stores registered university student accounts participating in peer book exchange.
- `id` (`BIGINT`, PK, `AUTO_INCREMENT`)
- `university_id` (`VARCHAR(64)`, `UNIQUE`, `NOT NULL`): Campus roll number or institutional student ID.
- `full_name` (`VARCHAR(128)`, `NOT NULL`): Student name.
- `email` (`VARCHAR(255)`, `UNIQUE`, `NOT NULL`): Institutional email address.
- `phone` (`VARCHAR(20)`, `NULL`): Optional contact number for campus handover coordination.
- `password_hash` (`VARCHAR(255)`, `NOT NULL`): `PBKDF2WithHmacSHA256` salted hash (`PBKDF2:65536:<salt>:<hash>`). Never plaintext.
- `department` (`VARCHAR(128)`, `NOT NULL`): Academic department (e.g., Computer Science, Mechanical).
- `semester` (`TINYINT UNSIGNED`, `NOT NULL`, `DEFAULT 1`): Academic semester (1–12).
- `campus_name` (`VARCHAR(128)`, `NOT NULL`, `DEFAULT 'Main Campus'`): Campus branch name.
- `created_at`, `updated_at` (`TIMESTAMP`).

### Table 2: `books`
Academic textbooks cataloged by students for sharing (`SWAP`, `GIVEAWAY`, `LENDING`).
- `id` (`BIGINT`, PK, `AUTO_INCREMENT`)
- `owner_id` (`BIGINT`, FK to `students.id`, `ON DELETE CASCADE`)
- `title` (`VARCHAR(255)`, `NOT NULL`)
- `author` (`VARCHAR(255)`, `NOT NULL`)
- `isbn` (`VARCHAR(32)`, `NULL`): 10- or 13-digit ISBN.
- `edition` (`VARCHAR(32)`, `NULL`)
- `course_code` (`VARCHAR(32)`, `NULL`): e.g., `CS301`, `EC501`.
- `subject` (`VARCHAR(128)`, `NOT NULL`): e.g., `Java`, `DBMS`, `DSA`, `Networks`.
- `condition_grade` (`ENUM('NEW', 'LIKE_NEW', 'GOOD', 'FAIR')`, `NOT NULL`, `DEFAULT 'GOOD'`)
- `sharing_mode` (`ENUM('SWAP', 'GIVEAWAY', 'LENDING')`, `NOT NULL`)
- `status` (`ENUM('AVAILABLE', 'RESERVED', 'ON_LOAN', 'UNAVAILABLE')`, `NOT NULL`, `DEFAULT 'AVAILABLE'`)
- `description` (`TEXT`, `NULL`): Condition notes and annotations.
- `image_url` (`VARCHAR(512)`, `NULL`): Resolved cover path or Open Library URL.
- `lending_max_duration_days` (`INT UNSIGNED`, `NULL`): Required when `sharing_mode = 'LENDING'` (1–180 days).
- `swap_preferences` (`TEXT`, `NULL`): Desired textbooks/topics when `sharing_mode = 'SWAP'`.
- `created_at`, `updated_at` (`TIMESTAMP`).

### Table 3: `exchange_requests`
Formal student requests submitted to initiate a `SWAP`, `GIVEAWAY`, or `LENDING` exchange.
- `id` (`BIGINT`, PK, `AUTO_INCREMENT`)
- `book_id` (`BIGINT`, FK to `books.id`, `ON DELETE CASCADE`)
- `requester_id` (`BIGINT`, FK to `students.id`, `ON DELETE CASCADE`)
- `owner_id` (`BIGINT`, FK to `students.id`, `ON DELETE CASCADE`)
- `exchange_mode` (`ENUM('SWAP', 'GIVEAWAY', 'LENDING')`, `NOT NULL`)
- `offered_book_id` (`BIGINT`, FK to `books.id`, `NULL`, `ON DELETE SET NULL`): Required when `SWAP`.
- `proposed_duration_days` (`INT UNSIGNED`, `NULL`): Required when `LENDING`.
- `request_message` (`TEXT`, `NULL`)
- `status` (`ENUM('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'EXPIRED')`, `NOT NULL`, `DEFAULT 'PENDING'`)
- `handover_location` (`VARCHAR(255)`, `NULL`)
- `handover_time` (`DATETIME`, `NULL`)
- `created_at`, `updated_at` (`TIMESTAMP`).

### Table 4: `exchanges`
Accepted exchange contracts tracking dual physical handover and lending return lifecycles.
- `id` (`BIGINT`, PK, `AUTO_INCREMENT`)
- `request_id` (`BIGINT`, `UNIQUE`, FK to `exchange_requests.id`, `ON DELETE RESTRICT`)
- `book_id` (`BIGINT`, FK to `books.id`, `ON DELETE RESTRICT`)
- `offered_book_id` (`BIGINT`, `NULL`, FK to `books.id`, `ON DELETE SET NULL`)
- `owner_id` (`BIGINT`, FK to `students.id`, `ON DELETE RESTRICT`)
- `requester_id` (`BIGINT`, FK to `students.id`, `ON DELETE RESTRICT`)
- `exchange_mode` (`ENUM('SWAP', 'GIVEAWAY', 'LENDING')`, `NOT NULL`)
- `status` (`VARCHAR(32)`, `NOT NULL`, `DEFAULT 'AWAITING_HANDOVER'`): `AWAITING_HANDOVER`, `ACTIVE`, `COMPLETED`, `RETURNED`, `OVERDUE`, `CANCELLED`, `DISPUTED`.
- `owner_handover_confirmed` (`BOOLEAN`, `NOT NULL`, `DEFAULT FALSE`)
- `requester_handover_confirmed` (`BOOLEAN`, `NOT NULL`, `DEFAULT FALSE`)
- `owner_return_confirmed` (`BOOLEAN`, `NOT NULL`, `DEFAULT FALSE`)
- `requester_return_confirmed` (`BOOLEAN`, `NOT NULL`, `DEFAULT FALSE`)
- `handover_location` (`VARCHAR(255)`, `NULL`)
- `handover_notes` (`TEXT`, `NULL`)
- `start_date`, `due_date`, `return_date` (`DATE`, `NULL`)
- `created_at`, `updated_at` (`TIMESTAMP`).

### Table 5: `reviews`
Mutual peer ratings submitted after completed/returned exchanges.
- `id` (`BIGINT`, PK, `AUTO_INCREMENT`)
- `exchange_id` (`BIGINT`, FK to `exchanges.id`, `ON DELETE CASCADE`)
- `reviewer_id` (`BIGINT`, FK to `students.id`, `ON DELETE CASCADE`)
- `reviewee_id` (`BIGINT`, FK to `students.id`, `ON DELETE CASCADE`)
- `rating` (`TINYINT UNSIGNED`, `NOT NULL`, `CHECK (rating BETWEEN 1 AND 5)`)
- `review_text` (`TEXT`, `NULL`)
- `created_at`, `updated_at` (`TIMESTAMP`)
- **Constraint:** `UNIQUE (exchange_id, reviewer_id)` ensures each participant can review an exchange at most once.

---

## 4. Transactional Integrity & Concurrency Control (Core JDBC)

1. **Preventing Double-Acceptance (`SELECT ... FOR UPDATE`):**
   `ExchangeRequestService.acceptRequest()` executes inside a manual transaction (`conn.setAutoCommit(false)`), locks the `exchange_requests` row and target/offered `books` rows in canonical order via `FOR UPDATE`, reserves the books, creates the `exchanges` row, and rejects competing `PENDING` requests.
2. **Swap Ownership Verification:**
   `ExchangeRequestService` locks and verifies `offeredBook.getOwnerId().equals(requesterId)` and `status = 'AVAILABLE'`.
3. **Dual Physical Handover & Atomic Ownership Transfer:**
   `ExchangeService.confirmHandover()` requires both `owner_handover_confirmed` and `requester_handover_confirmed` before transferring ownership (`SWAP`/`GIVEAWAY`) or transitioning to `ON_LOAN`/`ACTIVE` (`LENDING`).
4. **Dual Return Confirmation:**
   `ExchangeService.confirmReturn()` requires both participants to confirm return before restoring the book to `AVAILABLE` and marking the exchange `RETURNED`.
5. **Duplicate Review Prevention:**
   Enforced at both the database layer (`uk_reviews_exchange_reviewer`) and service layer (`ReviewService`).
