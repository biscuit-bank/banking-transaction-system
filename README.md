<div align="center">

# 🏦 Banking Transaction System (BTS)

**A web banking application designed to be built, tested and trusted.**

Customers open accounts and move money. Administrators watch over the bank.<br/>
Every rule is written down, numbered and testable.

![Java](https://img.shields.io/badge/Java-21%20LTS%20%2F%2017%2B-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-WAL%20Mode-003B57?logo=sqlite&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9%2B-C71A36?logo=apachemaven&logoColor=white)
![Backend Tests](https://img.shields.io/badge/JUnit%205%20%26%20MockMvc-88%2F88%20Passing-success?logo=junit5&logoColor=white)
![Selenium](https://img.shields.io/badge/Selenium%204-29%2F29%20POM%20Passing-43B02A?logo=selenium&logoColor=white)
![Postman](https://img.shields.io/badge/Postman%20API-111%2F111%20Assertions-FF6C37?logo=postman&logoColor=white)
![TestNG](https://img.shields.io/badge/TestNG-7.10-FF7F00)
![JaCoCo](https://img.shields.io/badge/JaCoCo-%E2%89%A590%25%20Domain-success?logo=junit5&logoColor=white)
![DEPI](https://img.shields.io/badge/DEPI-Software%20Testing-1F3A5F)
![License](https://img.shields.io/badge/license-MIT-blue)
![Status](https://img.shields.io/badge/status-Completed%20%26%20Defended-brightgreen)

[Quick start](#-quick-start) ·
[Status](#-project-status) ·
[Architecture](#-architecture) ·
[Business rules](#-business-rules-at-a-glance) ·
[API](#-rest-api) ·
[Testing & Automation](#-testing--ui-automation) ·
[Security](#-security) ·
[Docs](#-documentation) ·
[Team](#-team)

</div>

---

## 📖 Overview

The **Banking Transaction System (BTS)** is the final capstone project of the **DEPI Software Testing** track by the **Biscuit Bank Team** (completed and defended in **December 2026**). It is a complete full-stack web banking application built on **Java 21 / Spring Boot 3.5 / SQLite (WAL Mode)** with a responsive 5-page web portal (`index.html`, `customer.html`, `admin.html`, `403.html`, `404.html`), full transactional banking REST APIs, a **111-assertion Postman API suite**, and a standalone **Selenium 4 + TestNG Page Object Model (POM)** UI automation suite.

The project is **designed for testing from the first line**: every requirement has an ID (`25 US ⇄ 29 BRs ⇄ 89 TCs ⇄ 117 Automated Tests`), every error has a stable machine-readable code, every interactive UI element has a permanent `id`, demo data is deterministic, and time is controlled in tests via an injected `java.time.Clock`.

### ✨ Highlights

|                                          |                                                                                                                             |
| ---------------------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| 💰 **Exact money**                       | `BigDecimal` in Java, whole piasters (`BIGINT`) in SQLite. Zero floating-point rounding drift.                              |
| 🔒 **Secure by design**                  | 3-chain Spring Security 6.x, BCrypt (cost ≥ 10), `OwnershipGuard` (uniform HTTP 404 on IDOR), 24h `Idempotency-Key`.        |
| 📒 **Immutable ledger**                  | Every financial & supervisory event writes an append-only row with masked account numbers in audit logs.                    |
| ⚛️ **All or nothing**                    | SQLite Write-Ahead Logging (WAL) with single-writer pool, atomic `@Transactional` boundaries & 10-thread race testing.      |
| 🇪🇬 **Real figures**                      | Transfer limits and fees follow InstaPay Egypt; interest rates follow published Egyptian bank rates.                        |
| 🤖 **117 Automated Tests + 111 Postman** | **88/88 Backend** (79 Unit, 2 WAL Concurrency, 7 MockMvc Security/Regression) + **29/29 Selenium 4 POM** + **111 Postman**. |

---

## 🚦 Project status

> **Completed & Defended (December 2026).** All four project milestones, the full Spring Boot + SQLite WAL core banking & security backend, the live 5-page web portal on `localhost:8080`, **88/88 backend tests** (including PR #28 static review fixes and post-QA defect regression locks), **29/29 Selenium 4 POM UI tests**, **111/111 Postman API assertions**, and **89 Master Test Cases** are merged, verified on `main`, and defended.

| Area                                                                                     |    Status    |
| ---------------------------------------------------------------------------------------- | :----------: |
| Milestone 1: Project Proposal, Plan, Roles, KPIs & Risk Assessment                       | ✅ Completed |
| Milestone 2: Requirement Gathering & System Specification (25 US, 41 FRs, 29 BRs)        | ✅ Completed |
| Milestone 3: System Analysis, UML & DB Design, Architecture, UI, Test Plan, RTM & UAT    | ✅ Completed |
| Core Architecture, SQLite WAL Engine, Piaster Converter & Global Error Contract          | ✅ Completed |
| Registration, Login, BCrypt, Lockout (5 attempts / 15 min), Rate Limiting & RBAC         | ✅ Completed |
| Access Control & IDOR Protection (`OwnershipGuard`: HTTP 404 cross-customer / 403 Admin) | ✅ Completed |
| Account Opening (Savings, Checking, Fixed Deposit), 12-Digit Luhn & Zero-Balance Close   | ✅ Completed |
| Deposits, Withdrawals, Own-Account & Inter-Customer Transfers (Fees & 24h Idempotency)   | ✅ Completed |
| Statements, Date/Type Filters & Formula-Sanitized UTF-8 CSV Export (`=`, `+`, `-`, `@`)  | ✅ Completed |
| Admin Dashboard, Search, Freeze/Unfreeze (Mandatory Reason), Richest Report & Audit      | ✅ Completed |
| Monthly Savings Interest, Fixed Deposit Maturity & Cron Scheduler (`Africa/Cairo`)       | ✅ Completed |
| Live 5-Page Responsive Web Portal (`static/`: Login, Customer, Admin, 403, 404)          | ✅ Completed |
| **Backend Unit, Concurrency & Security Suite (88/88 JUnit 5 & MockMvc Passing)**         | ✅ Completed |
| **Milestone 4 — Selenium 4 POM UI Automation Suite (TestNG, 29/29 E2E in ~95s)**         | ✅ Completed |
| **Manual QA Execution (89 TCs · 79/87 Pass), Postman Suite (111/111) & Jira (39 Done)**  | ✅ Completed |
| **Final Defense Presentation, QA Infographic & Live Demonstration (December 2026)**      | ✅ Completed |

---

## 🚀 Quick start

**Prerequisites:** JDK 17+ (**JDK 21 LTS** recommended), Maven 3.9+, and Google Chrome (for Selenium UI tests — ChromeDriver is resolved automatically by Selenium Manager).

### 1. Clone the repository

```bash
git clone https://github.com/biscuit-bank/banking-transaction-system.git
cd banking-transaction-system
```

### 2. Start the Spring Boot application & live web portal

Windows PowerShell:

```powershell
mvn clean spring-boot:run
```

Or explicitly with the `dev` profile (**quotes are required in PowerShell**):

```powershell
mvn clean spring-boot:run "-Dspring-boot.run.profiles=dev"
```

macOS, Linux and Git Bash:

```bash
mvn clean spring-boot:run -Dspring-boot.run.profiles=dev
```

### 3. Open the live portal

Open <http://localhost:8080> in your browser.

| Portal / Resource            | URL / Credentials                                                                                                                  |
| ---------------------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| Login & Registration Gateway | <http://localhost:8080/> (`index.html`)                                                                                            |
| Customer Digital Banking UI  | <http://localhost:8080/customer.html> · Demo Login: `tarek.mansour@example.com` / `Customer@123`                                   |
| Admin Management Console     | <http://localhost:8080/admin.html> · Demo Login: `admin@bts.com` / `Admin@123`                                                     |
| Security Error Views         | <http://localhost:8080/403.html> · <http://localhost:8080/404.html>                                                                |
| Swagger UI (`dev` profile)   | <http://localhost:8080/swagger-ui.html>                                                                                            |
| Interactive UI/UX Prototype  | [Google Stitch Live Prototype](https://stitch.withgoogle.com/preview/6808874948880035503?node-id=96ca77e2f2e3497e86aedccbf40da2f5) |

### 4. Run Backend Tests (88 Unit, Concurrency, Security & Regression Tests)

```powershell
mvn clean test
```

Runs all **88 JUnit 5 tests** (**79** Unit & Domain Service tests, **2** 10-thread SQLite WAL Concurrency tests, and **7** Spring MockMvc Security, API Contract & Bug-Fix Regression tests) against clean isolated test databases under `target/`.

### 5. Run the Selenium 4 UI Automation Suite (29 E2E Tests)

The automation suite automatically detects if Spring Boot is running on `http://localhost:8080` (and falls back to an embedded JDK static server if offline), executing all **29 live Chrome E2E tests in ~95 seconds** with zero `Thread.sleep()` calls:

```powershell
cd bts-selenium-automation

# Run all 29 tests live in Google Chrome
mvn clean test

# Run explicitly against live Spring Boot on port 8080
mvn clean test "-DbaseUrl=http://localhost:8080"

# Run in headless Chrome mode (fast CI execution)
mvn clean test "-Dheadless=true"
```

- **TestNG HTML Report:** `bts-selenium-automation/target/surefire-reports/index.html`
- **Automatic Failure Screenshots:** `bts-selenium-automation/target/screenshots/`

### 6. Run the Postman REST API Suite (57 Requests / 111 Assertions)

Start the application on `http://localhost:8080` with the `dev` profile, import [`docs/postman/BTS_Postman_API_Test_Collection.json`](docs/postman/BTS_Postman_API_Test_Collection.json) into Postman, and execute via **Postman Collection Runner** (or Newman) to verify all **111/111 assertions** (0 errors, ~234 ms average response time).

<details>
<summary><b>🛠️ Troubleshooting</b></summary>

| Problem                                       | Fix                                                                                            |
| --------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| `Unknown lifecycle phase ".run.profiles=dev"` | You are in PowerShell. Wrap `-D...` arguments in double quotes as shown above.                 |
| `Port 8080 was already in use`                | Stop the existing Java process, or pass `"-Dspring-boot.run.arguments=--server.port=8081"`.    |
| `release version 21 not supported`            | Ensure JDK 21 LTS is installed and `JAVA_HOME` points to it.                                   |
| `WARNING: Unable to find CDP implementation`  | Normal Selenium info warning when Chrome is newer than DevTools; does not affect test results. |
| Running `mvn test` twice hits 5-account quota | Use `mvn clean test` so isolated SQLite files under `target/` are recreated cleanly every run. |

**Reset local database:** stop the application, delete `data/bank.db`, `data/bank.db-wal` and `data/bank.db-shm`, then restart.

</details>

---

## 🧩 Features

### Account types

|                         | **Savings**                 | **Checking**                  | **Fixed Deposit**                                           |
| ----------------------- | --------------------------- | ----------------------------- | ----------------------------------------------------------- |
| Purpose                 | Save and earn interest      | Daily spending                | Lock money for a fixed term                                 |
| Opening deposit         | at least 1,000.00 EGP       | 0.00 EGP to 100,000.00 EGP    | at least 5,000.00 EGP                                       |
| Minimum balance         | 1,000.00 EGP                | down to −1,000.00 (overdraft) | not applicable                                              |
| Interest                | 17.00% a year, paid monthly | none                          | 17.00% (12 months) or 17.75% (36 months), paid at maturity  |
| Deposit later           | yes                         | yes                           | no (`FD_DEPOSIT_NOT_ALLOWED`)                               |
| Withdraw / transfer out | keeping the minimum balance | down to the overdraft limit   | only on or after maturity & interest credited, full balance |

### Money operations

- **Core Transactions:** Deposits, withdrawals, own-account transfers (`0.00 EGP` fee), and inter-customer transfers (dynamic InstaPay fee calculation, upfront fee quote, and customer-scoped 24-hour `Idempotency-Key` deduplication).
- **Velocity Limits:** Enforced per transaction (`70,000 EGP`), per calendar day (`120,000 EGP`), and per calendar month (`400,000 EGP`).
- **Atomicity & Error Handling:** Failed operations return a deterministic `ErrorCode` (`Section 3.5` of Milestone 3) and roll back completely leaving all balances unchanged.

### Roles

- **Customer:** Manages own profile and accounts, opens/closes accounts, deposits, withdraws, transfers, and views/exports own statements.
- **Admin:** Views bank reserve metrics, searches customers and accounts, inspects top/richest customer rankings, freezes/unfreezes accounts with mandatory audit reasons, triggers monthly interest jobs, and inspects immutable audit logs. Admins are strictly prohibited from moving money or viewing password hashes (`ADM-07`, `US-25`).

---

## 🏗️ Architecture

### Layered Modular Monolith & 3-Chain Spring Security Pipeline

```mermaid
flowchart TD
    B["🌐 Browser<br/>Static Responsive Portal (HTML5 / Tailwind)"] --> S2["🛡️ FilterChain @Order(2)<br/>Static Portal Pages & Scoped CSP"]
    W["🖥️ Stateful Web Routes<br/>(/dashboard, /admin, /swagger-ui)"] --> S3["🛡️ FilterChain @Order(3)<br/>CSRF, Session Rotation, Strict CSP"]
    P["⚡ Postman / API Clients<br/>HTTP Basic (/api/v1/**)"] --> S1["🛡️ FilterChain @Order(1)<br/>Stateless RBAC, Rate Limiter, Strict CSP"]
    S1 --> RC["🔌 REST Controllers<br/>OwnershipGuard (404 IDOR) & DTO Validation"]
    S3 --> RC
    RC --> SV["⚙️ Application Services<br/>TransferExecutionService, Idempotency & @Transactional"]
    TH["⏰ InterestJobScheduler<br/>Injected java.time.Clock (Africa/Cairo)"] --> SV
    SV --> D["🧠 Core Banking Domain<br/>12-Digit Luhn, Fee Triplet & Account Rules"]
    SV --> R["🗄️ Repositories (Spring Data JPA)<br/>BigDecimal ⇄ BIGINT Piasters"]
    R --> DB[("💾 SQLite 3 (WAL Mode)<br/>Single-Writer Pool & Append-Only Ledger")]
```

| Layer        | Rule                                                                      |
| ------------ | ------------------------------------------------------------------------- |
| Controllers  | Translate HTTP, enforce `OwnershipGuard` checks. **No banking math.**     |
| Services     | Use cases, idempotency, limits, and atomic `@Transactional` boundaries.   |
| Domain       | Product invariants, Luhn validation, enums, and exact piaster arithmetic. |
| Repositories | Data access only (Spring Data JPA + `PiasterAttributeConverter`).         |

### Atomic Inter-Customer Transfer & Upfront Fee Quote Sequence

```mermaid
sequenceDiagram
    autonumber
    actor C as Customer
    participant UI as Web UI / REST Client
    participant TC as TransferController
    participant TES as TransferExecutionService
    participant ICS as InterCustomerTransferService
    participant DB as SQLite WAL DB

    Note over C,DB: Phase 1 — Upfront Fee Quote (US-16)
    C->>UI: Enter transfer details (src, dst, amount EGP)
    UI->>TC: POST /api/v1/transfers/quote
    TC->>TC: OwnershipGuard (404 on IDOR) & Luhn validation
    TC->>ICS: calculateFee(0.1%, min 0.50, max 20.00)
    ICS-->>TC: feeEgp, totalDebitEgp
    TC-->>UI: 200 OK QuoteResponse

    Note over C,DB: Phase 2 — Atomic SQLite WAL Execution & 24h Idempotency (US-15)
    C->>UI: Review modal & confirm transfer
    UI->>TC: POST /api/v1/transfers (Header: Idempotency-Key)
    TC->>TC: OwnershipGuard verifies customer owns source (404 if IDOR)
    TC->>TES: execute(src, dst, amount, customerId, key) [@Transactional]
    TES->>DB: Check (key, customerId) & 24h expiresAt (409 on payload conflict)
    TES->>ICS: Validate ACTIVE, limits, balance -> Debit src, Credit dst, Write TRANSFER_OUT + TRANSFER_IN + FEE
    TES->>DB: Persist IdempotencyKey & COMMIT Transaction
    DB-->>TES: Committed
    TES-->>UI: 201 Created OwnTransferResponse
```

### Account life cycle

```mermaid
stateDiagram-v2
    [*] --> ACTIVE : openAccount() [quota < 5 & min deposit met]
    ACTIVE --> FROZEN : admin freezeAccount(reason) [1..255 chars]
    FROZEN --> ACTIVE : admin unfreezeAccount(reason) [1..255 chars]
    ACTIVE --> CLOSED : owner closeAccount() [balance == 0.00 EGP]
    CLOSED --> [*]
```

A frozen account refuses every financial operation (`ACCOUNT_FROZEN`, HTTP `423 Locked`). A closed account stays in the system for its statement history, frees one slot from the 5-account limit, and can never be reopened (`ACCOUNT_CLOSED`).

### Data model

```mermaid
erDiagram
    USERS ||--o{ ACCOUNTS : "owns (max 5 non-closed)"
    ACCOUNTS ||--o{ TRANSACTIONS : "append-only rows"
    USERS ||--o{ IDEMPOTENCY_KEYS : "24h dedup keys (key, customer_id)"
    USERS ||--o{ AUDIT_LOGS : "immutable audit trail"
    USERS {
        long id PK
        string email UK
        string full_name
        string phone
        string password_hash
        string role
        int failed_attempts
        timestamp locked_until
    }
    ACCOUNTS {
        long id PK
        long user_id FK
        string account_number UK
        string account_type
        string status
        long balance
        decimal annual_interest_rate
        int term_months
        date maturity_date
        string last_interest_posted_month
        boolean interest_credited
    }
    TRANSACTIONS {
        long id PK
        string account_number
        string reference
        string type
        long amount
        long balance_after
        string description
        timestamp created_at
    }
    IDEMPOTENCY_KEYS {
        uuid id PK
        string key
        long customer_id
        string source_account_number
        string destination_account_number
        decimal amount_egp
        decimal fee_egp
        decimal source_balance_after
        decimal destination_balance_after
        timestamp created_at
        timestamp expires_at
    }
    AUDIT_LOGS {
        long id PK
        long actor_user_id
        string actor_identifier
        string action_code
        string target_resource
        string outcome
        string error_code
        string reason
        string client_ip
        timestamp created_at
    }
```

> **Why piasters?** SQLite has no exact decimal type (`REAL` uses floating point). Money is stored as integer whole piasters (`BIGINT`, where `100.25 EGP` is stored as `10025`) and converted to `BigDecimal` (scale 2, `HALF_UP`) in one centralized JPA converter (`PiasterAttributeConverter`).

---

## 📐 Business rules at a glance

| Rule                               | Value                                                                                             |
| ---------------------------------- | ------------------------------------------------------------------------------------------------- |
| Currency                           | EGP, two decimals (more decimals are rejected with `INVALID_AMOUNT`)                              |
| Maximum per transaction            | **70,000.00 EGP** (`BR-05`)                                                                       |
| Daily outgoing limit per account   | **120,000.00 EGP** (`BR-06`)                                                                      |
| Monthly outgoing limit per account | **400,000.00 EGP** (`BR-06`)                                                                      |
| Transfer fee (to another customer) | **0.1%**, minimum **0.50 EGP**, maximum **20.00 EGP** (`BR-26`). Free for own accounts (`BR-27`). |
| Savings minimum balance            | **1,000.00 EGP** (`BR-07`)                                                                        |
| Checking overdraft                 | Down to **−1,000.00 EGP** (`BR-10`)                                                               |
| Fixed Deposit                      | Minimum **5,000.00 EGP** (`BR-11`) · **12 months at 17.00%** · **36 months at 17.75%** (`BR-12`)  |
| Open accounts per customer         | Maximum **5** non-closed accounts (`BR-22`)                                                       |

<details>
<summary><b>Worked examples</b></summary>

| Situation                                          | Result                                                         |
| -------------------------------------------------- | -------------------------------------------------------------- |
| Savings balance 1,500.00, withdraw 500.00          | Succeeds, balance 1,000.00                                     |
| Savings balance 1,500.00, withdraw 500.01          | Rejected (`MIN_BALANCE_VIOLATION`): below the 1,000.00 minimum |
| Checking balance 0.00, withdraw 1,000.00           | Succeeds, balance −1,000.00                                    |
| Transfer 100.00 to another customer                | Fee 0.50 (0.1% is 0.10, so the 0.50 minimum applies)           |
| Transfer 20,000.00 or 70,000.00                    | Fee 20.00 (capped at the 20.00 maximum)                        |
| Monthly interest on a Savings balance of 12,000.00 | 12,000 × 17% ÷ 12 = 170.00 EGP                                 |
| Fixed Deposit 10,000.00 for 12 months              | Interest 1,700.00 EGP at maturity                              |
| Fixed Deposit 5,000.00 for 36 months               | Interest 2,662.50 EGP at maturity                              |

</details>

---

## 🔌 REST API

Base path `/api/v1` · Authentication: **HTTP Basic** (email and password) · Responses: JSON

| Method | Path                                                        | Who      | Purpose                                                       |
| ------ | ----------------------------------------------------------- | -------- | ------------------------------------------------------------- |
| `POST` | `/auth/register`                                            | Anyone   | Register a customer                                           |
| `POST` | `/auth/login` · `/auth/logout`                              | Anyone   | Authenticate session & rotate session ID / Logout             |
| `POST` | `/accounts`                                                 | Customer | Open Savings, Checking, or Fixed Deposit account              |
| `POST` | `/accounts/{accountNumber}/close`                           | Owner    | Close an ACTIVE account (balance must be 0.00 EGP; 404 IDOR)  |
| `POST` | `/transactions/deposit`                                     | Owner    | Deposit funds into own ACTIVE non-FD account (404 on IDOR)    |
| `POST` | `/transactions/withdraw`                                    | Owner    | Withdraw funds respecting account & velocity limits (404)     |
| `POST` | `/transactions/transfer-own`                                | Owner    | Zero-fee transfer between own accounts (404 on IDOR)          |
| `POST` | `/transfers/quote`                                          | Owner    | Preview upfront InstaPay fee quote & total debit (404 IDOR)   |
| `POST` | `/transfers` · `/transfers/own`                             | Owner    | Atomic transfer with customer-scoped 24h `Idempotency-Key`    |
| `GET`  | `/accounts/{accountNo}/statements`                          | Owner    | Paginated & filtered statement ledger (404 on IDOR)           |
| `GET`  | `/accounts/{accountNo}/statements/export`                   | Owner    | Download formula-sanitized UTF-8 CSV statement                |
| `GET`  | `/admin/dashboard` · `/admin/customers` · `/admin/accounts` | Admin    | Reserve metrics, directory search & richest customer report   |
| `POST` | `/admin/accounts/{accountNo}/freeze` · `/unfreeze`          | Admin    | Freeze / unfreeze account with mandatory reason (1–255 chars) |
| `POST` | `/admin/jobs/monthly-interest`                              | Admin    | Trigger idempotent monthly interest & FD maturity job         |
| `GET`  | `/admin/audit-logs`                                         | Admin    | Query newest-first immutable security & financial audit       |

Every error response follows a standardized JSON structure (`GlobalExceptionHandler`):

```json
{
	"timestamp": "2026-10-26T10:15:30Z",
	"status": 422,
	"error": "MIN_BALANCE_VIOLATION",
	"message": "Savings account balance cannot fall below the 1,000.00 EGP minimum.",
	"path": "/api/v1/transactions/withdraw",
	"details": []
}
```

|   HTTP    | Meaning                                                                                                                        |
| :-------: | ------------------------------------------------------------------------------------------------------------------------------ |
|    400    | Invalid input (`INVALID_AMOUNT`, `INVALID_ACCOUNT_NUMBER`, `SAME_ACCOUNT_TRANSFER`, `INVALID_SEARCH_QUERY`)                    |
| 401 / 403 | Unauthenticated / Unauthorized role (`ACCOUNT_LOCKED`, `ADMIN` attempting money operations)                                    |
|    404    | Account not found, **or belongs to another customer** (`ACCOUNT_NOT_FOUND` — SEC-02 IDOR protection)                           |
|    409    | Duplicate email or idempotency conflict (`DUPLICATE_EMAIL`, `IDEMPOTENCY_CONFLICT`)                                            |
| 422 / 423 | Business rule or state violation (`MIN_BALANCE_VIOLATION`, `OVERDRAFT_LIMIT_EXCEEDED`, `TXN_LIMIT_EXCEEDED`, `ACCOUNT_FROZEN`) |
|    429    | Rate limit threshold exceeded (`RATE_LIMIT_EXCEEDED`)                                                                          |

---

## 🧪 Testing & UI Automation

The system is verified end-to-end across static review, manual QA, unit, concurrency, security, REST API, and browser UI automation levels. The full **117-test automated regression suite + 111 Postman assertions** runs locally in **under 2 minutes** with **0 failures**.

| Level                                                                  | Tools & Techniques                                   | Result / Coverage                                   | State |
| ---------------------------------------------------------------------- | ---------------------------------------------------- | --------------------------------------------------- | :---: |
| Master Test Plan, Bidirectional RTM & 14 UAT Scenarios                 | EP, BVA, Decision Tables, State Transition           | `25 US ⇄ 29 BRs ⇄ 89 TCs` (79/87 Pass — 90.8%)      |  ✅   |
| Shift-Left Static Testing (Requirements & PR #28 Code/Security Review) | GitHub Protected `main`, PR Gate, Jira               | 5 critical/high defects blocked pre-merge           |  ✅   |
| **Backend Unit & Domain Services**                                     | **JUnit 5, Mockito, Clock Mocking, JaCoCo**          | **79 / 79 Passing** (≥90% domain coverage)          |  ✅   |
| **SQLite WAL Concurrency Integration**                                 | **Spring Boot Test, `CountDownLatch` (10 threads)**  | **2 / 2 Passing** (0 race conditions / lost writes) |  ✅   |
| **MockMvc Security, API Contracts & Bug-Fix Regression**               | **Spring MockMvc, `OwnershipGuard`, SecurityConfig** | **7 / 7 Passing** (IDOR 404, 409, BUG-04/10/11)     |  ✅   |
| **REST API Contract & Defect Re-Test Suite**                           | **Postman Collection Runner (57 requests)**          | **111 / 111 Assertions** (0 errors, 234 ms avg)     |  ✅   |
| **Functional UI E2E Automation (Live Chrome)**                         | **Selenium 4, TestNG 7.10, Explicit Waits, POM**     | **29 / 29 Passing** (~95s, zero `Thread.sleep`)     |  ✅   |
| **Defect Lifecycle & Governance**                                      | **Jira Sprint 4 + Zero-Relapse Regression Rule**     | **39 Done** (`BUG-04`, `BUG-10`, `BUG-11` locked)   |  ✅   |

### Shift-Left Static Review Case Study (`PR #28`)

Even with **79/79 Mockito unit tests passing**, isolated service mocks bypassed HTTP controllers, Spring Security filters, and persisted database constraints. Enforcing a static code review gate before merging `PR #28` blocked **5 critical/high defects**:

1. **CRITICAL — Access Control Bug (IDOR):** Close, withdraw, and transfer endpoints skipped ownership verification.
2. **BLOCKING — DB Entity Mismatch:** Used a fake in-memory UUID `User` instead of the persisted DB ID.
3. **HIGH — Idempotency Defect:** Global key without 24-hour TTL and outside the `@Transactional` boundary.
4. **HIGH — Testability Bypass:** `@Autowired` hardcoded UTC clock and ignored externalized `application.yml` rules.
5. **HIGH — Accounting Defect:** Post-fee balance recorded on `TRANSFER_OUT` and negative matured FD edge case.

> **Remediation trail:** `Request Changes → Fixed in bf967ff → PR #28 Merged (85/85) → +3 QA Fixes (BUG-04, BUG-10, BUG-11) Locked at 88/88`.

### Backend Automated Test Suite (`mvn clean test` — 88/88 Passing)

| Test Category                      | Count  | Test Classes & Coverage Focus                                                                                                                                                                                                                                                                                                                              |
| ---------------------------------- | :----: | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Unit & Domain Services             |   79   | `LuhnAccountNumberServiceTest` (1,000 unique Luhn IDs), `AccountOpeningServiceTest`, `AccountOpeningServiceFixedDepositTest`, `AccountClosureServiceTest`, `DepositServiceTest`, `CheckingWithdrawalServiceTest`, `SavingsWithdrawalServiceTest`, `FixedDepositWithdrawalServiceTest`, `OwnAccountTransferServiceTest`, `InterCustomerTransferServiceTest` |
| SQLite WAL Concurrency             |   2    | `ConcurrencyIntegrationTest`: 10 parallel threads via `CountDownLatch` on live SQLite WAL withdrawals & transfers (0 race errors)                                                                                                                                                                                                                          |
| MockMvc Security & Bug Regressions |   7    | `CustomerAccessControlTest` & `BugFixRegression`: uniform `404` on cross-customer IDOR, `409` idempotency conflict, `passwordHash` boundary & QA defect locks (`BUG-04`, `BUG-10`, `BUG-11`)                                                                                                                                                               |
| **Total**                          | **88** | **88 Passed · 0 Failed · 0 Skipped (`BUILD SUCCESS`)**                                                                                                                                                                                                                                                                                                     |

### Postman REST API Suite (`57 Requests · 111/111 Assertions`)

Verified against live `localhost:8080` (`17s 269ms` total run · `0` errors · `234 ms` average response time, well below the `KPI-05` `500 ms` P95 target):

- `01 · Auth, Registration & RBAC Security` (session rotation, uniform `INVALID_CREDENTIALS`, `TC-SEC-01` zero `passwordHash` leakage)
- `02 · Accounts Lifecycle, BVA & IDOR` (5-account quota, Luhn check, uniform `404` cross-customer IDOR guard)
- `03 · Deposits & Withdrawals (EP & BVA)` (limits, Savings `1,000 EGP` floor, Checking `-1,000 EGP` overdraft, 2-decimal precision)
- `04 · Transfers, Fee Matrix & Idempotency` (0.00 own vs. 0.1% `[0.50–20.00]` external, `201` replay / `409` conflict)
- `05 · Statements, Admin Governance & RBAC` (pagination, CSV sanitization, admin `403` separation of duties, audit log verification)
- `06 · Defect Re-test & Closure` (regression verification for `BUG-04`, `BUG-10`, and `BUG-11`)

### Selenium 4 POM Automation Breakdown (`bts-selenium-automation/` — 29/29 Passing)

| Test Suite Class              | Tests  | Key Flows Verified                                                                                                                                                                                                                                                 | Traceability                                                                |
| ----------------------------- | :----: | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------- |
| `AuthUiTest`                  |   6    | Lockout notice, live password complexity rules, 5-attempt lockout, Customer/Admin login redirects, Registration                                                                                                                                                    | `US-01`, `US-02`, `AUTH-01`, `AUTH-05..06`, `TC-AUTH-01..02`                |
| `CustomerFlowsUiTest`         |   10   | Dashboard balance toggle, Profile validation & readonly email, Open Account + 5/5 quota, Close zero-balance account, Deposit/Withdraw decimals, Inter-customer 0.1% fee & own-account 0.00 fee, Limits & 12-digit validation, Statements filter/pagination, Logout | `US-03`, `US-05..16`, `US-19`, `BR-01..27`, `TC-ACC-01..05`, `TC-TX-01..05` |
| `AdminFlowsUiTest`            |   9    | Default Dashboard, Customer search `<2` char rejection, Account status filters, Freeze & Unfreeze mandatory reasons, Audit Log filter & Inspect modal (zero secret exposure), Manual interest run, Richest Customer report, Admin Logout                           | `US-03`, `US-21..24`, `ADM-01..06`, `SEC-11`, `TC-ADM-02..05`, `TC-ACC-07`  |
| `SecurityAndResponsiveUiTest` |   4    | 403 Access Denied + Support Ticket modal, 404 Page Not Found + Network Status, Responsive Desktop `1366px` & Mobile `375px` (`TC-UI-01`), WCAG `<label for>` bindings (`TC-UI-03`)                                                                                 | `US-04`, `US-25`, `NFR-06`, `NFR-12`, `TC-UI-01`, `TC-UI-03`                |
| **Total**                     | **29** | **29 Passed · 0 Failed · 0 Skipped (`BUILD SUCCESS` against live `localhost:8080` in ~95s)**                                                                                                                                                                       | **Full UI Portal Coverage**                                                 |

---

## 🔐 Security

All application security architecture, audit logging (`AUD`), and vulnerability controls (`SEC-01` to `SEC-11`) are enforced server-side and locked behind automated tests:

- **3-Chain Spring Security Architecture:** Separates stateless `/api/**` (`@Order(1)`), static HTML portal assets (`@Order(2)` with scoped Tailwind/Fonts CSP), and stateful web routes (`@Order(3)` with strict `script-src 'self'` CSP and CSRF).
- **Passwords & Lockout (`AUTH-05`, `AUTH-06`, `SEC-03`):** Salted BCrypt hashing (cost factor ≥ 10), generic `INVALID_CREDENTIALS` error messages to prevent user enumeration, and 5-attempt / 15-minute lockout (`US-02`).
- **Access Control & IDOR (`SEC-01`, `SEC-02`, `US-04`):** Deny-by-default routing, strict `ADMIN` HTTP `403` separation of duties on customer money endpoints, and centralized `OwnershipGuard` across Account Closure, Deposits, Withdrawals, Transfers, Quotes, and Statements. Cross-customer requests log an `IDOR_ACCESS_DENIED` audit event and return a uniform **HTTP 404 (`ACCOUNT_NOT_FOUND`)**—never 403—preventing account enumeration.
- **Serialization Boundary & Secrets (`SEC-08`, `SEC-11`):** Zero secrets or `.db` files committed in Git; account numbers masked in audit logs; entity serialization hardened so `passwordHash` is never exposed in DTOs or admin search API responses (locked by automated API assertions).
- **CSV Formula Injection Defense (`STM-03`):** Statement CSV exports neutralize leading formula characters (`=`, `+`, `-`, `@`) before streaming UTF-8 output.
- **Customer-Scoped Idempotency (`US-15`, `US-16`):** `TransferExecutionService` enforces atomic `(key, customer_id)` deduplication with 24-hour TTL (`expiresAt`) and returns `409 IDEMPOTENCY_CONFLICT` on mismatched payloads.
- **Sessions & Cookies (`AUTH-07`, `SEC-06`, `US-03`):** Session ID rotation on login, 15-minute idle expiry, `HttpOnly`, `SameSite=Lax`.

---

## ⚙️ Configuration

All business parameters live in [`application.yml`](src/main/resources/application.yml).

| Setting                                                       | Purpose                                                                                          |
| ------------------------------------------------------------- | ------------------------------------------------------------------------------------------------ |
| `bank.limits.*`                                               | Per-transaction (`70,000`), daily (`120,000`) and monthly (`400,000`) limits                     |
| `bank.fee.*`                                                  | Transfer fee rate (`0.1%`), minimum (`0.50 EGP`) and maximum (`20.00 EGP`)                       |
| `bank.savings.*` · `bank.checking.*` · `bank.fixed-deposit.*` | Interest rates, minimum balances, overdraft limit, and lock-in terms                             |
| `bank.jobs.*`                                                 | `Africa/Cairo` timezone and Cron schedules for monthly savings interest & daily FD maturity      |
| `bank.admin.email` · `bank.admin.password`                    | Initial administrator bootstrap (supports `BANK_ADMIN_EMAIL` and `BANK_ADMIN_PASSWORD` env vars) |
| `spring.datasource.url`                                       | SQLite database path, WAL mode, and busy-timeout settings                                        |

---

## 🗂️ Project structure

```text
banking-transaction-system/
├── milestone-1/                 Project Proposal, Plan, Roles Matrix, KPIs, and Risk Assessment PDFs
├── milestone-2/                 Requirement Gathering Specification PDF (Stories, FRs, NFRs, Business Rules)
├── milestone-3/                 Master System Design, UML & DB Models, Architecture, UI, Test Plan, RTM & UAT PDF
├── docs/
│   ├── postman/                 BTS_Postman_API_Test_Collection.json (57 requests / 111 assertions)
│   ├── qa/                      BTS_testcases.xlsx (89 Master TCs) & BTS_Bug_Report.docx
│   ├── BTS_Software_Testing_Deck.pptx
│   ├── BTS_DEPI_Software_Testing_QA_Infographic.pdf
│   └── BTS_DEPI_Software_Testing_QA_Infographic.pptx
├── src/main/java/com/depi/bank/
│   ├── api/                     REST controllers (Auth, Accounts, Transactions, Transfers, Statements, Admin), Exception Handler
│   ├── config/                  SecurityConfig (3-Chain), OwnershipGuard, RateLimitingFilter, ClockConfig, SeedDataLoader
│   ├── domain/                  Entities (User, Account, Transaction, AuditLog, IdempotencyKey), LuhnAccountNumberService, MoneyUtils, PiasterAttributeConverter
│   │   └── account/             Enums (AccountStatus, AccountType, TransactionType)
│   ├── exception/               BankException and standardized ErrorCode enum
│   ├── repository/              Spring Data JPA repositories (User, Account, Transaction, AuditLog, IdempotencyKey)
│   ├── scheduler/               InterestJobScheduler (JOB-01 monthly savings interest & JOB-02 FD maturity)
│   └── service/                 Account Opening/Closure, Deposit, Checking/Savings/FD Withdrawals, Own & Inter-Customer Transfers, TransferExecutionService, Statements, CSV Export, Admin & Audit
├── src/main/resources/
│   ├── application.yml          Externalized limits, fees, interest rates, Cron jobs & SQLite WAL configuration
│   └── static/                  Finalized 5-page responsive banking portal (index, customer, admin, 403, 404)
├── src/test/java/               88 Backend tests (79 JUnit 5 unit, 2 SQLite WAL concurrency & 7 MockMvc security/regression tests)
├── bts-selenium-automation/     Standalone Maven + Selenium 4 + TestNG POM UI Automation Suite (29 E2E Tests)
│   ├── pom.xml & testng.xml     TestNG suite configuration & failure screenshot listener
│   ├── src/test/java/com/depi/bank/ui/
│   │   ├── base/                BasePage (Explicit Waits), BaseUiTest (Auto localhost:8080 detection), Listener
│   │   ├── pages/               AuthPage, CustomerPortalPage, AdminConsolePage, ErrorPage
│   │   └── tests/               AuthUiTest, CustomerFlowsUiTest, AdminFlowsUiTest, SecurityAndResponsiveUiTest
│   └── src/test/resources/ui/   Bundled fallback static UI pages for offline CI execution
└── data/                        SQLite database file (created at runtime, excluded via .gitignore)
```

---

## 📚 Documentation

All project management, engineering specifications, and final defense deliverables are organized by milestone:

|     Milestone     | Document Category              | Document Title                                                                         | Location / File                                                                                                                                                                                                                                                                                      |
| :---------------: | :----------------------------- | :------------------------------------------------------------------------------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
|  **Milestone 1**  | Project Management             | Project Proposal                                                                       | [`milestone-1/project-proposal.pdf`](milestone-1/project-proposal.pdf)                                                                                                                                                                                                                               |
|  **Milestone 1**  | Project Management             | Project Plan                                                                           | [`milestone-1/project-plan.pdf`](milestone-1/project-plan.pdf)                                                                                                                                                                                                                                       |
|  **Milestone 1**  | Project Management             | Task Assignment & Peer-Review Matrix                                                   | [`milestone-1/task-assignment-and-roles.pdf`](milestone-1/task-assignment-and-roles.pdf)                                                                                                                                                                                                             |
|  **Milestone 1**  | Project Management             | Key Performance Indicators (KPIs)                                                      | [`milestone-1/KPIs.pdf`](milestone-1/KPIs.pdf)                                                                                                                                                                                                                                                       |
|  **Milestone 1**  | Project Management             | Risk Assessment & Mitigation Plan                                                      | [`milestone-1/risk-assessment-and-mitigation-plan.pdf`](milestone-1/risk-assessment-and-mitigation-plan.pdf)                                                                                                                                                                                         |
|  **Milestone 2**  | Requirements & Specifications  | Requirement Gathering                                                                  | [`milestone-2/requirement-gathering.pdf`](milestone-2/requirement-gathering.pdf)                                                                                                                                                                                                                     |
|  **Milestone 3**  | Architecture, Design, QA & UAT | System Analysis, UML, DB Design, Architecture, API, UI Prototype, Test Plan, RTM & UAT | [`milestone-3/system-design-and-test-plan.pdf`](milestone-3/system-design-and-test-plan.pdf)                                                                                                                                                                                                         |
|  **Milestone 3**  | Interactive UI/UX Wireframes   | Google Stitch Live Interactive Prototype (Customer & Admin Portals + Modals)           | [Open Live Prototype on Google Stitch](https://stitch.withgoogle.com/preview/6808874948880035503?node-id=96ca77e2f2e3497e86aedccbf40da2f5)                                                                                                                                                           |
|  **Milestone 4**  | UI Test Automation             | Selenium 4 + TestNG POM Automation Suite Guide & 29 E2E Tests                          | [`bts-selenium-automation/README.md`](bts-selenium-automation/README.md)                                                                                                                                                                                                                             |
|  **Milestone 4**  | API Test Suite                 | Postman REST API & Defect Re-Test Collection (57 Requests / 111 Assertions)            | [`docs/postman/BTS_Postman_API_Test_Collection.json`](docs/postman/BTS_Postman_API_Test_Collection.json)                                                                                                                                                                                             |
|  **Milestone 4**  | Manual QA & Defects            | Master Test Cases Execution Sheet (89 TCs) & Bug Report                                | [`docs/qa/BTS_testcases.xlsx`](docs/qa/BTS_testcases.xlsx) · [`docs/qa/BTS_Bug_Report.docx`](docs/qa/BTS_Bug_Report.docx)                                                                                                                                                                            |
| **Final Defense** | Presentation & QA Summary      | Final Defense Slide Deck & Software Testing QA Infographic (PDF / PPTX)                | [`docs/BTS_Software_Testing_Deck.pptx`](docs/BTS_Software_Testing_Deck.pptx) · [`docs/BTS_DEPI_Software_Testing_QA_Infographic.pdf`](docs/BTS_DEPI_Software_Testing_QA_Infographic.pdf) · [`docs/BTS_DEPI_Software_Testing_QA_Infographic.pptx`](docs/BTS_DEPI_Software_Testing_QA_Infographic.pptx) |

---

## 👥 Team

|  #  | Name                 | Role                                            | GitHub                                                                                                                                                                                                   |
| :-: | -------------------- | ----------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
|  1  | **Muhammad Sayyid**  | Tech Lead, Software Architect & AppSec Engineer | [![@M07ammadSayed](https://img.shields.io/badge/@M07ammadSayed-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/M07ammadSayed)                                                |
|  2  | **Somia Rashad**     | QA Lead & Test Automation Engineer              | [![@SomaiAghaa](https://img.shields.io/badge/@SomaiAghaa-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/SomaiAghaa)                                                         |
|  3  | **Asmaa Mohamed**    | Frontend & UI Engineer                          | [![@Asmaa--Mohamed28](https://img.shields.io/badge/@Asmaa--Mohamed28-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Asmaa-Mohamed28)                                        |
|  4  | **Aladdin Ahmed**    | Core Banking Logic Engineer                     | [![@AlaadinAhmed](https://img.shields.io/badge/@AlaadinAhmed-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/AlaadinAhmed)                                                   |
|  5  | **Aghapy Antonious** | Backend Services & Admin Engineer               | [![@aghapyantoniouswaheeb--dotcom](https://img.shields.io/badge/@aghapyantoniouswaheeb--dotcom-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/aghapyantoniouswaheeb-dotcom) |

---

## 🤝 Contributing and Git workflow

```text
main   ← stable, protected
 └── feature/<JIRA-KEY>-short-name
      ├── fix/<JIRA-KEY>-short-name
      ├── test/<JIRA-KEY>-short-name
      └── docs/short-name
```

- **Protected `main`:** Changes are reviewed via Pull Requests before merging to keep `main` runnable at all times.
- **Commit messages:** Conventional Commits (`feat:`, `fix:`, `test:`, `docs:`, `refactor:`, `chore:`).
- **Rules of the road:**
    - Money is always `BigDecimal` in Java and whole piasters (`BIGINT`) in SQLite. Never `double` or `float`.
    - Never modify shared database table names or `ErrorCode` enum names without team alignment.
    - Keep permanent HTML element IDs intact to preserve Selenium 4 POM locator stability.
    - Never commit `.env` files, `target/` build outputs, or SQLite `.db` files.

---

## ⚠️ Known limitations

- **Spring Boot 3.5** reached the end of free commercial security updates in June 2026 (`Risk R-10`). This is accepted for a local offline demonstration; the production upgrade path to Spring Boot 4.1 is documented.
- **SQLite** permits a single concurrent writer and lacks a native exact decimal type (`Risk R-05`), mitigated via `BIGINT` piasters and WAL mode with immediate locking.
- Deposits simulate cash counter deposits (`TXN-01`) and all demo seed data is strictly fictional.
- Designed for local execution and academic defense demonstration, not public internet exposure.

---

## 📄 License

Released under the **MIT License**. See the [LICENSE](LICENSE) file.

Third-party libraries (Spring Boot, Hibernate, SQLite JDBC, Selenium, TestNG, springdoc, and others) retain their respective licenses.

<div align="center">

Built with care for the **DEPI Software Testing** final project.

</div>
