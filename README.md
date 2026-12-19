# Student Peer-to-Peer Book Exchange System (Book4u)

> **Your Books. Your Campus. Your Community.**

[![Java](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](#)
[![Servlet](https://img.shields.io/badge/Servlet%20API-Jakarta%206.0-blue.svg)](#)
[![Server](https://img.shields.io/badge/Server-Apache%20Tomcat%2010.1+-yellow.svg)](#)
[![Database](https://img.shields.io/badge/Database-MySQL%208.x-blue.svg)](#)
[![Connectivity](https://img.shields.io/badge/Connectivity-Core%20JDBC-green.svg)](#)
[![Frontend](https://img.shields.io/badge/Frontend-HTML5%20%7C%20CSS3%20%7C%20JS-red.svg)](#)
[![Build](https://img.shields.io/badge/Build-Maven%203.x-purple.svg)](#)
[![Render](https://img.shields.io/badge/Deploy-Render%20Docker-46E3B7?logo=render&logoColor=white)](#cloud-deployment-on-render-free-tier)

> **Cloud Deployment Target:** Render (`render.yaml` + `Dockerfile`) paired with external MySQL 8 (e.g., Alwaysdata / TiDB Cloud)

---

## 1. Project Overview

**Book4u** (Student Peer-to-Peer Book Exchange System) is a university campus textbook-sharing platform built to solve textbook affordability and physical waste in higher education. Students often buy expensive academic textbooks that sit idle after semester exams.

Book4u connects students within a trusted campus community so they can discover, request, exchange, gift, or temporarily borrow textbooks directly from verified peers—accessible through both a **modern web portal** and an **interactive Java console application**.

### Supported Sharing Modes (Strictly Zero Commercial Buying/Selling)

In strict compliance with academic requirements, **there is NO payment, currency, cart, or selling functionality**:

1. **SWAP** — Bilateral textbook trade. Student A trades an available book they own for a textbook listed by Student B.
2. **GIVEAWAY** — Altruistic gifting. Senior or graduating students pass textbooks down to juniors with zero cost or return obligation.
3. **LENDING** — Time-bound loan. A student temporarily lends a reference book or lab manual with an agreed duration (1–180 days) and dual-confirmed return tracking.

### Key Capabilities

- **Student Authentication & Profile Security:** Registration with institutional metadata, PBKDF2WithHmacSHA256 salted password hashing, HTTP session fixation protection, `HttpOnly`/`SameSite=Lax` cookies, and CSRF Origin validation.
- **Book Management & 5-Tier Cover Resolution:** Full CRUD for academic textbook listings with automatic cover resolution (local physical assets, ISBN-13/10 Open Library Covers API, curated textbook catalog).
- **Multi-Criteria Discovery & Search:** Search and filter by keyword, title, author, ISBN, subject, department, course code, condition grade, sharing mode, and campus with pagination.
- **Transactional Exchange Lifecycle:** Request creation, owner acceptance/rejection, requester cancellation, automatic rejection of competing pending requests, and dual-party confirmation for both physical handover and lending returns.
- **Peer Reviews:** Mutual 1–5 star ratings and feedback for completed/returned exchanges.
- **Production-Safe Schema Initialization:** Non-destructive startup schema inspection (`DatabaseInitializer`) with zero automatic `DROP`/`ALTER` statements.

---

## 2. Technology Stack & Architecture

Book4u uses **Core Java 21, OOP principles, Jakarta Servlets 6.0, Core JDBC, and MySQL 8**—intentionally avoiding heavy ORM/DI frameworks (no Spring Boot, no Hibernate, no React) so every HTTP route, SQL query, row lock, and transaction boundary remains explicit and transparent.

| Layer | Technology |
| :--- | :--- |
| **Language** | Java 21 (LTS) |
| **Web Layer** | Jakarta Servlet API 6.0 (`jakarta.servlet.*`) |
| **Server / Container** | Apache Tomcat 10.1.20 (Embedded via `TomcatRunner` & WAR deployable) |
| **CLI Interface** | Interactive Terminal Application (`Book4uConsole`) via Maven `-Pconsole` profile |
| **Data Access** | Core JDBC (`java.sql.PreparedStatement`, `SELECT ... FOR UPDATE`, manual ACID transactions) |
| **Database Engine** | MySQL 8.x (`InnoDB`, `utf8mb4_unicode_ci`) |
| **Frontend** | HTML5, Responsive CSS3, Vanilla JavaScript (ES6+ Fetch API) |
| **JSON Serialization** | Google Gson 2.11.0 |
| **Security** | PBKDF2WithHmacSHA256 (65,536 iterations + 16-byte `SecureRandom` salt) |
| **Build & Testing** | Apache Maven 3.x (`mvnw`/`mvnw.cmd`), JUnit 5, H2 In-Memory DB (MySQL mode) |

---

## 3. Project Folder Structure

```text
Book4u/
├── pom.xml                                        # Maven configuration (WAR + console profile)
├── mvnw / mvnw.cmd                                # Cross-platform Maven Wrapper
├── start-server.bat                               # Windows one-click Embedded Tomcat launcher
├── Dockerfile / render.yaml                       # Multi-stage container & Render free-tier Blueprint
│
├── database/
│   ├── book_exchange_db.sql                       # Full local schema DDL & seed data
│   ├── schema.sql                                 # Reference DDL
│   ├── sample-data.sql                            # Demonstration dataset
│   └── validate_schema.sql                        # Read-only schema & integrity audit SQL
│
├── docs/
│   ├── BOOK4U_ER_DIAGRAM.md                       # 5-table Mermaid ER diagram & cardinality
│   ├── DATABASE_DESIGN.md                         # Schema dictionary, indexes & state machines
│   ├── SYSTEM_ARCHITECTURE.md                     # Layered architecture & request flow
│   ├── PROJECT_OVERVIEW.md                        # Academic scope & sharing modes
│   ├── SECURITY_AUDIT.md                          # Session, CSRF, credential & probe spec
│   ├── DEMO_GUIDE.md                              # Seed data & viva demonstration walkthrough
│   └── DEVELOPMENT_ROADMAP.md                     # Phased engineering milestones
│
├── src/
│   ├── main/
│   │   ├── java/com/bookexchange/
│   │   │   ├── config/                            # DBConnection, DatabaseInitializer, SecurityConfigListener
│   │   │   ├── console/                           # Book4uConsole (Interactive CLI app)
│   │   │   ├── dao/                               # UserDAO, BookDAO, ExchangeRequestDAO, ExchangeDAO, ReviewDAO
│   │   │   ├── filter/                            # CharacterEncodingFilter, LoggingFilter, AuthenticationFilter
│   │   │   ├── model/                             # User, Book, ExchangeRequest, Exchange, Review POJOs
│   │   │   ├── service/                           # Business logic & ACID transaction orchestration
│   │   │   ├── servlet/                           # AuthServlet, UserServlet, ProfileServlet, BookServlet,
│   │   │   │                                      # ExchangeRequestServlet, ExchangeServlet, ReviewServlet, HealthCheckServlet
│   │   │   └── util/                              # PasswordUtil, ValidationUtil, BookCoverResolver
│   │   ├── resources/
│   │   │   ├── db.properties                      # Local JDBC configuration template
│   │   │   ├── schema_init.sql                    # Non-destructive production DDL
│   │   │   ├── book_exchange_db.sql               # Resource schema copy
│   │   │   └── demo_seed_data.sql                 # Academic demo seed records
│   │   └── webapp/                                # HTML5 pages, CSS3, Vanilla JS, cover assets, WEB-INF/web.xml
│   │
│   └── test/java/com/bookexchange/                # TomcatRunner + JUnit 5 unit/integration/concurrency suites
│
├── .github/workflows/maven.yml                    # CI workflow (JDK 21 + mvn clean verify)
└── README.md                                      # Project documentation
```

---

## 4. Local Setup & Execution Guide

### Prerequisites

- **JDK 21** (`java -version`)
- **MySQL Server 8.x** running on port `3306`
- **Maven Wrapper** included (`.\mvnw.cmd` on Windows, `./mvnw` on Linux/macOS)

### Step 1: Initialize the MySQL Database

Create the database and tables using the provided schema script:

```bash
mysql -u root -p < src/main/resources/book_exchange_db.sql
```

*(Optional)* Load demonstration students, textbooks, and sample exchange requests:

```bash
mysql -u root -p book_exchange_db < src/main/resources/demo_seed_data.sql
```

### Step 2: Configure Database Credentials Securely

Never commit real passwords to Git. Create `src/main/resources/db.properties.local` (already excluded by `.gitignore`):

```properties
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/book_exchange_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
db.username=root
db.password=YOUR_MYSQL_PASSWORD
```

Alternatively, supply credentials via environment variables:

```powershell
$env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"
```

### Step 3: Run the Application

#### Option A: Run the Web Application (Embedded Apache Tomcat 10.1)

On Windows:
```powershell
.\start-server.bat
```
Or directly via Maven on any OS:
```powershell
.\mvnw.cmd test-compile exec:java
```
Open **`http://localhost:8080/Book4u/`** (or `http://localhost:8080/`) in your browser.

#### Option B: Run the Interactive Console Application (CLI)

```powershell
.\mvnw.cmd compile exec:java -Pconsole
```

#### Option C: Build WAR and Deploy to External Tomcat 10.1

```powershell
.\mvnw.cmd clean package
# Deploy target/Book4u.war into <TOMCAT_HOME>/webapps/
```

### Cloud Deployment on Render (Free Tier)

Book4u deploys as a single Docker container (`Dockerfile` + `render.yaml`) on Render's free Web Service plan. Because Render does not bundle free managed MySQL, pair it with a free external MySQL database (e.g., **Alwaysdata** or **TiDB Cloud Starter**):

1. Create a free MySQL database and copy your JDBC connection details.
2. In Render, choose **New + -> Blueprint** (or **New + -> Web Service** with Docker runtime) pointing to `render.yaml`.
3. Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in Render Environment Variables (`APP_ENV=production` and `CATALINA_OPTS=-Xms128m -Xmx320m` are configured in `render.yaml`).
4. Verify `/api/health/ready` returns `UP` (`DatabaseInitializer` automatically initializes empty databases using `schema_init.sql`).

---

## 5. REST API Reference

| Area | Endpoint | Purpose |
| :--- | :--- | :--- |
| **Health** | `GET /api/health`, `/live`, `/ready` | Container liveness & MySQL/schema readiness probes |
| **Auth** | `POST /api/auth/register`, `/login`, `/logout`, `GET /status` | Student registration, session login/logout |
| **Profile** | `GET /api/profile`, `POST /update`, `POST /password` | Profile management & PBKDF2 password change |
| **Books** | `GET/POST/PUT/DELETE /api/books` | Catalog search/filtering, pagination, CRUD |
| **Requests** | `GET/POST /api/exchange-requests`, `/{id}/accept\|reject\|cancel` | Request lifecycle & atomic reservation |
| **Exchanges** | `GET /api/exchanges`, `POST /{id}/confirm-handover\|confirm-return\|cancel` | Dual handover & loan return confirmation |
| **Reviews** | `GET /api/reviews`, `POST /api/reviews` | Post-exchange peer ratings (1–5 stars) |

---

## 6. Running Automated Tests

Run the full JUnit 5 + H2 integration/concurrency test suite without requiring a live MySQL instance:

```powershell
.\mvnw.cmd clean test
```

---

## 7. Documentation Index

- [Project Overview](docs/PROJECT_OVERVIEW.md)
- [System Architecture](docs/SYSTEM_ARCHITECTURE.md)
- [Database ER Diagram](docs/BOOK4U_ER_DIAGRAM.md)
- [Database Design & Dictionary](docs/DATABASE_DESIGN.md)
- [Security Audit & Hardening](docs/SECURITY_AUDIT.md)
- [Demo & Viva Walkthrough Guide](docs/DEMO_GUIDE.md)
- [Development Roadmap](docs/DEVELOPMENT_ROADMAP.md)
