# Book4u — Development Roadmap

This roadmap tracks the engineering milestones for the **Book4u** campus peer-to-peer book exchange platform.

---

## Roadmap Overview

```mermaid
flowchart LR
    P1["Phase 1: Core Architecture & DB"] --> P2["Phase 2: Auth & PBKDF2 Security"]
    P2 --> P3["Phase 3: Catalog, Covers & Search"]
    P3 --> P4["Phase 4: Exchange & Handover Lifecycle"]
    P4 --> P5["Phase 5: Concurrency, Reviews & CLI"]
    P5 --> P6["Phase 6: Cloud & Campus Pilot"]
```

---

## Phase Breakdown

### Phase 1: Core Architecture & Database Foundation *(Completed)*
- [x] Establish Maven project structure (`Java 21`, Jakarta Servlet 6.0, Apache Tomcat 10.1, MySQL 8).
- [x] Implement `DBConnection` with cloud/local credential resolution and URL credential redaction.
- [x] Implement production-safe non-destructive `DatabaseInitializer` (`schema_init.sql`).
- [x] Implement `/api/health`, `/api/health/live`, and `/api/health/ready` diagnostic endpoints.

### Phase 2: Student Authentication & Security Hardening *(Completed)*
- [x] PBKDF2WithHmacSHA256 salted password hashing and constant-time verification (`PasswordUtil`).
- [x] Registration, login (with session fixation defense), logout, and profile management (`AuthServlet`, `ProfileServlet`, `UserServlet`).
- [x] `AuthenticationFilter` with Origin-based CSRF protection and `SecurityConfigListener` (`HttpOnly`, `SameSite=Lax`, dynamic `Secure`).

### Phase 3: Textbook Catalog, Cover Resolution & Discovery *(Completed)*
- [x] Book listing CRUD with strict ownership authorization (`BookService`, `BookServlet`).
- [x] 5-tier `BookCoverResolver` (local assets, Open Library Covers API by ISBN-13/10, curated academic catalog).
- [x] Multi-criteria search and filtering (keyword, title, author, ISBN, subject, department, course code, condition, sharing mode, campus) with pagination and LIKE wildcard escaping.

### Phase 4: Exchange Request Workflow & Dual Confirmation *(Completed)*
- [x] `SWAP`, `GIVEAWAY`, and `LENDING` request validation and automatic competing-request rejection.
- [x] Dual-confirmation physical handover, atomic ownership transfer (`SWAP`/`GIVEAWAY`), loan due-date tracking & dual-confirmed return (`LENDING`), and pre-handover cancellation.

### Phase 5: Concurrency Safety, Peer Reviews & Console CLI *(Completed)*
- [x] Canonical lock ordering (`SELECT ... FOR UPDATE`) to eliminate AB-BA swap deadlocks.
- [x] Post-exchange peer reviews (`Review`, `ReviewDAO`, `ReviewService`, `ReviewServlet`).
- [x] Interactive terminal client (`Book4uConsole`) launched via `.\mvnw.cmd compile exec:java -Pconsole`.
- [x] 190+ JUnit 5 + H2 integration, validation, security, and concurrency tests.

### Phase 6: Future Enhancements *(Planned)*
- [ ] Campus institutional SSO / email domain verification hooks.
- [ ] Direct and circular multi-way SWAP match recommendations.
- [ ] Digital Book Passport reading history timeline and automated overdue reminders.
