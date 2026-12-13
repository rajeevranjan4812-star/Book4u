# Book4u — System Architecture Document

## 1. Architectural Philosophy

Book4u is built on a clean, decoupled, multi-tier architecture prioritizing **transparency, testability, predictable performance, and strict separation of concerns**.

Rather than obscuring SQL behind Object-Relational Mapping (ORM) frameworks like Hibernate or JPA, Book4u intentionally utilizes **Core Java JDBC** (`PreparedStatement` and explicit `Connection` transaction boundaries). This design decision provides:

1. **Explicit Query Control:** Direct, hand-tuned, index-optimized SQL queries with `LIMIT`/`OFFSET` pagination and zero hidden N+1 queries.
2. **Pedagogical Clarity:** Clear separation between `Model` (POJOs), `DAO` (raw SQL), `Service` (business rules & ACID transactions), `Servlet` (HTTP/JSON controllers), and `Console` (CLI client).
3. **Low Memory Footprint:** Eliminates proxy/reflection overhead and entity dirty-checking caches.
4. **Zero Commercial Transactions:** Architecture strictly governs peer-to-peer sharing (`SWAP`, `GIVEAWAY`, `LENDING`) with no payment or cart modules.

---

## 2. Layered Architecture Overview

```mermaid
flowchart TD
    subgraph Clients ["Presentation Interfaces"]
        Web["Web Portal (HTML5 + CSS3 + Vanilla JS Fetch API)"]
        CLI["Console Application (Book4uConsole -Pconsole)"]
    end

    subgraph WebLayer ["Jakarta Servlet 6.0 / Apache Tomcat 10.1"]
        Filters["Servlet Filters: CharacterEncoding -> Logging -> Authentication / CSRF"]
        Servlets["REST Servlets: Auth, User, Profile, Book, ExchangeRequest, Exchange, Review, HealthCheck"]
        Gson["Google Gson 2.11.0 (JSON Serialization)"]
    end

    subgraph Core ["Shared Business & Persistence Core (com.bookexchange.*)"]
        Services["Service Layer: UserService, BookService, ExchangeRequestService, ExchangeService, ReviewService"]
        Utils["Utilities: PasswordUtil (PBKDF2), ValidationUtil, BookCoverResolver"]
        DAOs["DAO Layer: UserDAO, BookDAO, ExchangeRequestDAO, ExchangeDAO, ReviewDAO"]
        Models["POJO Models: User, Book, ExchangeRequest, Exchange, Review"]
    end

    subgraph Storage ["Database Layer (MySQL 8.x InnoDB)"]
        DBConn["DBConnection Factory + DatabaseInitializer (@WebListener)"]
        Tables["5 Core Tables: students, books, exchange_requests, exchanges, reviews"]
    end

    Web -->|JSON over HTTP| Filters
    Filters --> Servlets
    Servlets <--> Gson
    Servlets --> Services
    CLI --> Services
    Services --> Utils
    Services --> DAOs
    DAOs --> Models
    DAOs --> DBConn
    DBConn --> Tables
```

---

## 3. Component Breakdown & Responsibilities

### 3.1 Web Frontend (`src/main/webapp/`)
- **Technology:** HTML5, Responsive CSS3 (`css/style.css`), Vanilla JavaScript (`js/app.js`, `auth.js`, `books.js`, `requests.js`, `cover-resolver.js`, `store.js`).
- **Role:** Client-side rendering and asynchronous Fetch API integration with `/api/*` endpoints.

### 3.2 Console Application (`com.bookexchange.console`)
- **`Book4uConsole.java`:** Menu-driven terminal interface launched via `.\mvnw.cmd compile exec:java -Pconsole`, reusing `UserService`, `BookService`, `ExchangeRequestService`, and `ExchangeService` directly.

### 3.3 Filter & Lifecycle Listeners (`com.bookexchange.filter`, `com.bookexchange.config`)
- **`CharacterEncodingFilter`:** Enforces UTF-8 encoding and sets no-cache headers for dynamic/static assets where appropriate.
- **`LoggingFilter`:** Logs HTTP method, URI, status code, and execution latency.
- **`AuthenticationFilter`:** Enforces session authentication on protected pages/APIs, blocks APIs with `503` if schema is blocked, and enforces Origin-based CSRF checks on `POST`/`PUT`/`DELETE`.
- **`DatabaseInitializer`:** `@WebListener` performing non-destructive schema verification on startup.
- **`SecurityConfigListener`:** Configures `HttpOnly`, `SameSite=Lax`, and environment-aware `Secure` cookie attributes.

### 3.4 Servlet Controllers (`com.bookexchange.servlet`)
- **`AuthServlet` (`/api/auth/*`):** Registration, login (with session fixation defense), logout, session status.
- **`ProfileServlet` (`/api/profile/*`) & `UserServlet` (`/api/users`):** Student profile retrieval, updates, and password changes.
- **`BookServlet` (`/api/books/*`):** Search, multi-criteria filtering, pagination, and owned listing CRUD.
- **`ExchangeRequestServlet` (`/api/exchange-requests/*`):** Submitting, accepting, rejecting, and cancelling requests.
- **`ExchangeServlet` (`/api/exchanges/*`):** Dual-confirmed handover, return, and pre-handover cancellation.
- **`ReviewServlet` (`/api/reviews/*`):** Post-exchange peer ratings and reviews.
- **`HealthCheckServlet` (`/api/health/*`):** Liveness (`/live`), readiness (`/ready`), and composite health diagnostics.

### 3.5 Service & DAO Layers (`com.bookexchange.service`, `com.bookexchange.dao`)
- **Service Layer:** Enforces business invariants, ownership checks (IDOR protection), input validation, and explicit JDBC transaction boundaries (`setAutoCommit(false)`, `commit()`, `rollback()`).
- **DAO Layer:** Executes parameterized `PreparedStatement` queries with `SELECT ... FOR UPDATE` row locks, `LIMIT 1` point lookups, and connection propagation across multi-step transactions.

---

## 4. Security & Environment Architecture

1. **Environment Decoupling:** `DBConnection` prioritizes cloud environment variables (`DB_URL`, `MYSQL_URL`, `DATABASE_URL`, `MYSQLHOST`...) and falls back to `src/main/resources/db.properties.local` / `db.properties` only in non-production environments.
2. **Credential Redaction:** Connection strings are parsed via `DBConnection.parseDatabaseUrl()` and redacted via `sanitizeUrl()` before any logging.
3. **Cryptographic Password Storage:** `PasswordUtil` hashes passwords with `PBKDF2WithHmacSHA256` (65,536 iterations, 16-byte random salt) and verifies in constant time via `MessageDigest.isEqual()`.
4. **Referential Lineage:** Active/completed transactions in `exchanges` use `ON DELETE RESTRICT` to prevent accidental deletion of historical exchange records.
