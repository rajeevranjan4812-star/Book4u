# Book4u — Sample Data & Project Demonstration Guide

This guide documents the demonstration dataset, environment setup, execution workflows, and viva walkthrough scenarios for **Book4u**.

---

## 1. Sample Dataset & Demo Accounts

Seed scripts available in the repository:
- [src/main/resources/schema_init.sql](../src/main/resources/schema_init.sql) — Non-destructive production DDL (tables & indexes only).
- [src/main/resources/demo_seed_data.sql](../src/main/resources/demo_seed_data.sql) — Lightweight demo seed data for `book_exchange_db`.
- [database/sample-data.sql](../database/sample-data.sql) — Full reset + sample dataset for local demonstrations.
- [database/validate_schema.sql](../database/validate_schema.sql) — Read-only SQL audit script verifying constraints and integrity.

### Seeded Student Accounts
All seeded accounts share the development password **`Password@123`** (stored as `PBKDF2WithHmacSHA256` hashes, never plaintext):

| ID | University ID | Name | Email | Department | Campus |
| :---: | :--- | :--- | :--- | :--- | :--- |
| `1` | `U2023CS001` | Aarav Sharma | `aarav.sharma@campus.edu` | Computer Science | Main Campus |
| `2` | `U2023EC015` | Priya Patel | `priya.patel@campus.edu` | Electronics & Communication | Main Campus |
| `3` | `U2022ME042` | Rohan Verma | `rohan.verma@campus.edu` | Mechanical Engineering | North Campus |
| `4` | `U2024IS030` | Ananya Iyer | `ananya.iyer@campus.edu` | Information Science | South Campus |

---

## 2. Quick Local Setup & Execution

### Step 1: Load Schema & Sample Data into MySQL 8
```bash
mysql -u root -p < src/main/resources/book_exchange_db.sql
mysql -u root -p book_exchange_db < database/sample-data.sql
mysql -u root -p book_exchange_db < database/validate_schema.sql
```

### Step 2: Set Local MySQL Credentials
Create `src/main/resources/db.properties.local` (git-ignored):
```properties
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/book_exchange_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
db.username=root
db.password=YOUR_MYSQL_PASSWORD
```

### Step 3: Launch Web Portal or Console CLI
- **Web Application (Embedded Tomcat 10.1):**
  ```powershell
  .\start-server.bat
  # Open http://localhost:8080/Book4u/
  ```
- **Interactive Console Application (Java 21 CLI):**
  ```powershell
  .\mvnw.cmd compile exec:java -Pconsole
  ```

---

## 3. End-to-End Demonstration Scenarios

### Scenario A: Discovery, Multi-Criteria Search & Health Probes
1. Open `http://localhost:8080/Book4u/` and verify the navbar indicator reports **Tomcat & MySQL: Connected** (`GET /api/health`).
2. Search by keyword (`"Silberschatz"`), ISBN (`"9780134685991"`), subject (`DBMS`), sharing mode (`LENDING`), or campus (`Main Campus`).
3. Confirm cover resolution displays local high-resolution assets and Open Library covers by ISBN.

### Scenario B: Bilateral `SWAP` Exchange & Dual Confirmation
1. Log in as **Priya** (`priya.patel@campus.edu` / `Password@123`).
2. Request **Aarav's** `Effective Java` (`SWAP`) and offer Priya's `Introduction to Algorithms (CLRS)`.
3. Log in as **Aarav** (`aarav.sharma@campus.edu` / `Password@123`) and **Accept** the request:
   - Both books transition to `RESERVED`.
   - Any competing `PENDING` requests for either book are automatically `REJECTED`.
   - A new `exchanges` row is created in `AWAITING_HANDOVER`.
4. Confirm physical handover as **both** Aarav and Priya:
   - Only after dual confirmation does ownership swap atomically and status transition to `COMPLETED`.
5. Submit a 1–5 star peer review via `POST /api/reviews` and verify duplicate reviews are rejected (`HTTP 409 Conflict`).

### Scenario C: Time-Bound `LENDING` & Return Lifecycle
1. Request `Database System Concepts` (`LENDING`) with a proposed duration (e.g., `15` days, within the 30-day limit).
2. Accept and confirm handover by both students &rarr; Book becomes `ON_LOAN`, exchange becomes `ACTIVE` with computed `due_date`.
3. Confirm physical return by both students &rarr; Book returns to `AVAILABLE`, exchange becomes `RETURNED`.

### Scenario D: Automated Concurrency & Integrity Verification
Run the full automated JUnit 5 + H2 integration test suite to demonstrate race-condition protection (`SELECT ... FOR UPDATE`), deadlock-free lock ordering, PBKDF2 security, and non-destructive startup schema auditing:
```powershell
.\mvnw.cmd clean test
```
