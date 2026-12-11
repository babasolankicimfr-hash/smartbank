# SmartBank — Digital Banking & ATM Simulation System

SmartBank is a full-stack digital banking and ATM simulation platform inspired by modern unified banking applications (such as YONO SBI). Built with **Java 21 / Spring Boot 3.4**, **Spring Security (JWT + BCrypt)**, **MySQL 8.0**, **React 18**, **Tailwind CSS**, and **Docker**.

> **Disclaimer**: This is an educational software engineering simulation. It does not integrate with real banking networks or process real money.

---ś

## Architecture & Tech Stack

| Layer | Technologies |
| --- | --- |
| **Backend** | Java 21, Spring Boot 3.4.1, Spring Security, Spring Data JPA / Hibernate, Bean Validation, OpenAPI/Swagger, OpenPDF, JUnit 5, Mockito, JaCoCo |
| **Frontend** | React 18, Vite, React Router v7, Tailwind CSS, Axios, Recharts, Lucide Icons, Vitest + React Testing Library |
| **Database** | MySQL 8.0 (InnoDB, normalized schema with 9 core tables + announcements & support tickets) |
| **DevOps & Quality** | Maven, Vite, SonarQube (`sonar-project.properties`), Postman Collection |

---

## Project Structure

```text
smartbank/
├── backend/                  # Spring Boot REST API + JUnit/Mockito tests
│   ├── src/main/java/com/smartbank/
│   │   ├── config/           # SecurityConfig, OpenApiConfig, DataSeeder
│   │   ├── controller/       # REST Controllers (Auth, Account, Transaction, ATM, Pin, Beneficiary, Admin, Support)
│   │   ├── dto/              # Validated Java Record DTOs
│   │   ├── entity/           # JPA Entities mapped to MySQL tables
│   │   ├── enums/            # Domain enums
│   │   ├── exception/        # GlobalExceptionHandler + custom banking exceptions
│   │   ├── repository/       # Spring Data JPA repositories with PESSIMISTIC_WRITE locks
│   │   ├── security/         # JWT service, token revocation blacklist, sliding-window rate limiter
│   │   ├── service/          # Service interfaces & implementations
│   │   └── util/             # BankingUtils & DtoMapper
├── frontend/                 # React + Vite + Tailwind CSS + Vitest
│   ├── src/
│   │   ├── api/              # Axios client with JWT & session expiration interceptors
│   │   ├── components/       # AppLayout, SmartBankLogo, ProtectedRoute, TransactionReceiptModal
│   │   ├── context/          # AuthContext
│   │   └── pages/            # 18 pages including Virtual ATM Simulation Kiosk
├── database/
│   └── schema.sql            # Normalized MySQL 8.0+ schema (11 tables)
├── postman/
│   └── SmartBank.postman_collection.json
└── sonar-project.properties
```

---

## Database Schema (MySQL 8.0+)

Core normalized tables defined in [schema.sql](database/schema.sql):
1. `users` — BCrypt password hashes, roles (`CUSTOMER`, `ADMIN`), lockouts, password reset tokens
2. `customers` — Customer KYC metadata (`customer_id`, `full_name`, `phone`, `address`, `pan_number`)
3. `bank_accounts` — `DECIMAL(19,2)` balances, daily withdrawal/transfer limits, optimistic `@Version`, `ACTIVE`/`INACTIVE`/`FROZEN`
4. `transactions` — Immutable ledger with unique `transaction_ref`, `idempotency_key`, `balance_after`, `channel`, `flagged_suspicious`
5. `beneficiaries` — Saved verified transfer recipients
6. `atm_cards` — 16-digit virtual cards with BCrypt `pin_hash` and 3-attempt lockout tracking
7. `notifications` — Transaction, security, and system alerts
8. `admin_users` — Bank operations staff metadata
9. `audit_logs` — Immutable security & operational audit log
10. `bank_announcements` & `support_tickets` — Service announcements and customer support requests

---

## Local Development Setup

### 1. Initialize Local MySQL (`localhost:3306`)
Run the following in MySQL Workbench or MySQL CLI as `root`, then load `database/schema.sql`:
```sql
CREATE DATABASE IF NOT EXISTS smartbank_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'smartbank'@'localhost' IDENTIFIED BY 'smartbank123';
GRANT ALL PRIVILEGES ON smartbank_db.* TO 'smartbank'@'localhost';
FLUSH PRIVILEGES;
```
Or set `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` environment variables before starting the backend.

### 2. Run Backend (Java 21+ & Maven)
```bash
cd backend
mvn clean test
mvn spring-boot:run
```
- **Backend REST API**: `http://localhost:8080/api`
- **Swagger / OpenAPI UI**: `http://localhost:8080/swagger-ui.html`

### 3. Run Frontend (Node 18+ / 20+)
```bash
cd frontend
npm install
npm test
npm run dev
```
- **Frontend App**: `http://localhost:5173`

### Optional: SonarQube Analysis
Start a local SonarQube server on `http://localhost:9000`, then run:
```bash
cd backend && mvn clean verify sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.login=<TOKEN>
```

---

## Demo Accounts (Seeded Automatically)

| Role | Login Identifier | Password | ATM Card Number | ATM PIN |
| --- | --- | --- | --- | --- |
| **Customer 1** | `SB100001` or `401100001001` | `Customer@123` | `4532000010001001` | `1234` |
| **Customer 2** | `SB100002` or `401100001002` | `Customer@123` | `4532000010001002` | `4321` |
| **Admin** | `ADMIN001` (`admin@smartbank.edu`) | `Admin@123` | N/A | N/A |

---

## Security Features Implemented
- **BCrypt Hashing**: Passwords and 4-digit ATM PINs are hashed with BCrypt; never stored or returned in plain text.
- **Role-Based Access Control**: Strict `CUSTOMER` and `ADMIN` separation; Admins cannot view customer passwords, PINs, or reset tokens.
- **JWT + Logout Revocation**: Token blacklist revokes JWTs on logout.
- **Deadlock-Safe Atomic Transfers**: Transfers acquire `PESSIMISTIC_WRITE` row locks in ascending account ID order within `@Transactional`.
- **Duplicate Prevention**: Unique `idempotency_key` rejects accidental double submissions (`409 Conflict`).
- **PIN & Login Lockout**: 3 consecutive wrong ATM PIN attempts lock the card for 15 minutes (persisted in `REQUIRES_NEW` transaction).
- **Rate Limiting**: Sliding-window rate limiter protects auth, withdrawal, and transfer endpoints (`429 Too Many Requests`).
- **Suspicious Activity Flagging**: High-value (≥ ₹50,000) or rapid burst debits are automatically flagged for Admin review.
