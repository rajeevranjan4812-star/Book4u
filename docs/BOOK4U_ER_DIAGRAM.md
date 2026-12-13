# Book4u — Complete Entity-Relationship (ER) Architecture

## 1. Executive Summary

This document defines the relational database architecture for **Book4u**, a university campus peer-to-peer textbook sharing platform, as implemented in [schema_init.sql](../src/main/resources/schema_init.sql).

The schema is normalized to **Third Normal Form (3NF)** using **5 core InnoDB tables**, enforces referential integrity via foreign keys, and supports the three zero-cost sharing modes:
1. **SWAP** — Mutual bilateral book exchange with reciprocal ownership transfer.
2. **GIVEAWAY** — Altruistic book transfer with zero return or commercial obligation.
3. **LENDING** — Time-bound loan with dual handover and dual return confirmation (`ACTIVE`, `OVERDUE`, `RETURNED`).

---

## 2. Complete Mermaid ER Diagram (5 Core Tables)

```mermaid
erDiagram
    STUDENTS ||--o{ BOOKS : "owns (owner_id)"
    STUDENTS ||--o{ EXCHANGE_REQUESTS : "submits (requester_id)"
    STUDENTS ||--o{ EXCHANGE_REQUESTS : "receives (owner_id)"
    BOOKS ||--o{ EXCHANGE_REQUESTS : "requested book (book_id)"
    BOOKS ||--o{ EXCHANGE_REQUESTS : "offered swap book (offered_book_id)"

    EXCHANGE_REQUESTS ||--|| EXCHANGES : "fulfilled by (request_id)"
    BOOKS ||--o{ EXCHANGES : "primary book (book_id)"
    BOOKS ||--o{ EXCHANGES : "offered swap book (offered_book_id)"
    STUDENTS ||--o{ EXCHANGES : "owner (owner_id)"
    STUDENTS ||--o{ EXCHANGES : "requester (requester_id)"

    EXCHANGES ||--o{ REVIEWS : "rated in (exchange_id)"
    STUDENTS ||--o{ REVIEWS : "writes (reviewer_id)"
    STUDENTS ||--o{ REVIEWS : "receives (reviewee_id)"

    STUDENTS {
        bigint id PK
        varchar university_id UK "Campus roll number"
        varchar full_name
        varchar email UK "Institutional email"
        varchar phone
        varchar password_hash "PBKDF2WithHmacSHA256"
        varchar department
        tinyint semester "1 to 12"
        varchar campus_name "Default: Main Campus"
        timestamp created_at
        timestamp updated_at
    }

    BOOKS {
        bigint id PK
        bigint owner_id FK "References students(id)"
        varchar title
        varchar author
        varchar isbn
        varchar edition
        varchar course_code
        varchar subject
        enum condition_grade "NEW, LIKE_NEW, GOOD, FAIR"
        enum sharing_mode "SWAP, GIVEAWAY, LENDING"
        enum status "AVAILABLE, RESERVED, ON_LOAN, UNAVAILABLE"
        text description
        varchar image_url
        int lending_max_duration_days "Mandatory if LENDING"
        text swap_preferences "Desired books if SWAP"
        timestamp created_at
        timestamp updated_at
    }

    EXCHANGE_REQUESTS {
        bigint id PK
        bigint book_id FK "References books(id)"
        bigint requester_id FK "References students(id)"
        bigint owner_id FK "References students(id)"
        enum exchange_mode "SWAP, GIVEAWAY, LENDING"
        bigint offered_book_id FK "Nullable; required for SWAP"
        int proposed_duration_days "Nullable; required for LENDING"
        text request_message
        enum status "PENDING, ACCEPTED, REJECTED, CANCELLED, EXPIRED"
        varchar handover_location
        datetime handover_time
        timestamp created_at
        timestamp updated_at
    }

    EXCHANGES {
        bigint id PK
        bigint request_id UK "Unique FK to exchange_requests(id)"
        bigint book_id FK "References books(id)"
        bigint offered_book_id FK "Nullable FK to books(id)"
        bigint owner_id FK "References students(id)"
        bigint requester_id FK "References students(id)"
        enum exchange_mode "SWAP, GIVEAWAY, LENDING"
        varchar status "AWAITING_HANDOVER, ACTIVE, COMPLETED, RETURNED, OVERDUE, CANCELLED, DISPUTED"
        boolean owner_handover_confirmed
        boolean requester_handover_confirmed
        boolean owner_return_confirmed
        boolean requester_return_confirmed
        varchar handover_location
        text handover_notes
        date start_date
        date due_date
        date return_date
        timestamp created_at
        timestamp updated_at
    }

    REVIEWS {
        bigint id PK
        bigint exchange_id FK "References exchanges(id)"
        bigint reviewer_id FK "References students(id)"
        bigint reviewee_id FK "References students(id)"
        tinyint rating "CHECK (1 to 5)"
        text review_text
        timestamp created_at
        timestamp updated_at
    }
```

---

## 3. Relationship Cardinalities & Referential Integrity Rules

| Parent Table | Child Table | Foreign Key Column | Cardinality | Delete Rule & Business Invariant |
| :--- | :--- | :--- | :--- | :--- |
| `students` | `books` | `owner_id` | **1 : N** | `ON DELETE CASCADE` (Blocked in service layer if book has active exchange). |
| `books` | `exchange_requests` | `book_id` | **1 : N** | `ON DELETE CASCADE` for unaccepted requests on deleted books. |
| `students` | `exchange_requests` | `requester_id`, `owner_id` | **1 : N** | `ON DELETE CASCADE`. |
| `books` | `exchange_requests` | `offered_book_id` | **1 : N** | `ON DELETE SET NULL`. |
| `exchange_requests` | `exchanges` | `request_id` | **1 : 1** | `ON DELETE RESTRICT` + `UNIQUE (request_id)` guarantees at most one exchange per accepted request. |
| `books` | `exchanges` | `book_id` | **1 : N** | `ON DELETE RESTRICT` prevents deleting textbooks referenced by an exchange record. |
| `books` | `exchanges` | `offered_book_id` | **1 : N** | `ON DELETE SET NULL`. |
| `students` | `exchanges` | `owner_id`, `requester_id` | **1 : N** | `ON DELETE RESTRICT` preserves exchange accountability. |
| `exchanges` | `reviews` | `exchange_id` | **1 : 2** | `ON DELETE CASCADE` + `UNIQUE (exchange_id, reviewer_id)` ensures at most one review per participant per exchange. |
| `students` | `reviews` | `reviewer_id`, `reviewee_id` | **1 : N** | `ON DELETE CASCADE`. |

---

## 4. Indexing Strategy Matrix

| Table | Index Name | Columns Indexed | Query Target / Optimization |
| :--- | :--- | :--- | :--- |
| `students` | `idx_students_email` | `(email)` | Fast login & duplicate email lookup |
| `students` | `idx_students_dept` | `(department)` | Department filtering |
| `students` | `idx_students_campus` | `(campus_name)` | Campus branch filtering |
| `books` | `idx_books_owner` | `(owner_id)` | "My Books" queries |
| `books` | `idx_books_title`, `idx_books_author`, `idx_books_isbn` | `(title)`, `(author)`, `(isbn)` | Catalog search & exact ISBN point lookup |
| `books` | `idx_books_subject`, `idx_books_course`, `idx_books_mode`, `idx_books_status` | Single-column filters | Subject, course, mode, and status filters |
| `books` | `idx_books_status_created` | `(status, created_at DESC)` | Ordered catalog pagination |
| `books` | `idx_books_owner_status_created` | `(owner_id, status, created_at DESC)` | Owner dashboard filtering |
| `books` | `idx_books_subject_status`, `idx_books_mode_status` | `(subject, status)`, `(sharing_mode, status)` | Combined catalog filtering |
| `exchange_requests` | `idx_requests_dup_check` | `(book_id, requester_id, status)` | Fast duplicate pending request prevention |
| `exchange_requests` | `idx_requests_owner_created`, `idx_requests_requester_created` | `(owner_id, created_at DESC)`, `(requester_id, created_at DESC)` | Ordered inbox/sent views |
| `exchanges` | `idx_exchanges_book_status` | `(book_id, status)` | Active exchange protection check |
| `exchanges` | `idx_exchanges_owner_updated`, `idx_exchanges_requester_updated` | `(owner_id, updated_at DESC)`, `(requester_id, updated_at DESC)` | Student exchange timeline |

---

## 5. Normalization Compliance (3NF)

1. **First Normal Form (1NF):** Every column holds an atomic scalar value with no repeating groups or comma-delimited arrays.
2. **Second Normal Form (2NF):** Every table uses a surrogate `BIGINT AUTO_INCREMENT` primary key (`id`), so all non-key attributes depend on the full primary key.
3. **Third Normal Form (3NF):** Transitive dependencies are avoided—`exchanges` references `exchange_requests(id)` and `books(id)` by foreign key rather than duplicating book titles or student names, and `reviews` references `exchanges(id)` directly.
