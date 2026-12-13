# Book4u — Project Overview

## 1. Executive Summary

**Book4u** is a university campus peer-to-peer book exchange platform designed to address textbook affordability and physical waste in higher education. University students spend substantial sums each semester purchasing academic textbooks that sit idle after final exams.

Book4u provides a trusted, hyper-local, campus-exclusive platform where university students can discover, exchange, give away, or temporarily lend textbooks directly to their peers through both a **web portal** and an **interactive Java console interface**.

> **Tagline:** *Your Books. Your Campus. Your Community.*

---

## 2. Core Philosophy & Value Proposition

1. **Academic Sustainability:** Extends the lifecycle of physical academic books across student generations.
2. **Financial Relief:** Eliminates redundant semester expenditures by facilitating zero-cost book sharing.
3. **Hyper-Local Trust:** Enables direct, safe, in-person campus handovers (e.g., Central Library, Student Center) with dual-party confirmation.
4. **Architectural Transparency:** Built on Core Java 21, Jakarta Servlets 6.0, and raw JDBC (`PreparedStatement`) to clearly demonstrate HTTP lifecycles, OOP layering, and ACID database transactions without ORM magic.

---

## 3. Supported Book Sharing Modes

Book4u is intentionally engineered **without commercial buying, selling, or payment transactions**. It exclusively supports three sharing mechanisms:

| Mode | Identifier | Description | Financial Transaction |
| :--- | :--- | :--- | :--- |
| **Swap** | `SWAP` | Direct bilateral book exchange. Student A offers Book X in exchange for Book Y from Student B. | **None (\$0)** |
| **Giveaway** | `GIVEAWAY` | Altruistic gifting. Senior or graduating students pass books down to juniors with no return obligation. | **None (\$0)** |
| **Lending** | `LENDING` | Temporary loan for a defined duration (1–180 days) with an agreed return date and dual return confirmation. | **None (\$0)** |

---

## 4. Key Stakeholders

- **Student Owners / Lenders:** Students listing textbooks they hold for swapping, lending, or giving away.
- **Student Requesters / Borrowers:** Students searching for course-aligned materials by title, author, ISBN, subject, department, course code, condition, or sharing mode.
- **Peer Reviewers:** Participants rating completed or returned exchanges (1–5 stars) to build campus trust.

---

## 5. Implemented Capabilities

- **Java 21 + Jakarta Servlets 6.0** deployed on Embedded Apache Tomcat 10.1 (`TomcatRunner`) or external Tomcat via `Book4u.war`.
- **Interactive Console Client (`Book4uConsole`)** sharing the exact same Service and DAO layers (`-Pconsole`).
- **Native JDBC (`DBConnection` + DAOs)** with parameterized SQL, `SELECT ... FOR UPDATE` row-level locking, and explicit `commit`/`rollback` transaction boundaries.
- **PBKDF2WithHmacSHA256** salted password hashing (`PasswordUtil`), session fixation protection, `HttpOnly`/`SameSite=Lax` cookies (`SecurityConfigListener`), and CSRF Origin verification (`AuthenticationFilter`).
- **Automated JUnit 5 + H2 Test Suite** covering validation, concurrency race conditions, IDOR authorization checks, schema initialization safety, and servlet endpoints.
