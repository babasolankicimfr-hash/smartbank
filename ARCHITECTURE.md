# SmartBank ATM & Digital Banking Simulation - Architecture & Design

## System Overview
SmartBank is a full-stack digital banking and ATM simulation platform inspired by YONO SBI, built with:
- **Backend**: Java 21, Spring Boot 3.4, Spring Security (JWT + BCrypt), Spring Data JPA / Hibernate, OpenAPI/Swagger, Bucket4j/Sliding-Window Rate Limiter, JUnit 5, Mockito
- **Frontend**: React 18, Vite, Tailwind CSS, Axios, Recharts, Lucide React, jsPDF
- **Database**: MySQL 8.0 (9 normalized core tables + announcements & support tables)
- **DevOps & Quality**: Docker, Docker Compose, JaCoCo, SonarQube configuration, Postman Collection

## Database Schema (MySQL 8.0)
1. `users` - Authentication credentials (`password_hash`), role (`CUSTOMER`, `ADMIN`), account lock & reset tokens
2. `customers` - Customer KYC profile (`customer_id`, `full_name`, `phone`, `address`, `dob`, `pan_number`)
3. `bank_accounts` - Account balance (`DECIMAL(19,2)`), `account_number`, `account_type`, `status`, daily limits, `@Version` optimistic lock
4. `transactions` - Immutable ledger with `transaction_ref`, `idempotency_key`, `amount`, `balance_after`, `channel`, `flagged_suspicious`
5. `beneficiaries` - Saved transfer recipients per customer
6. `atm_cards` - Virtual ATM card (`card_number`, `pin_hash`, `failed_pin_attempts`, `pin_locked_until`, `card_status`)
7. `notifications` - Real-time customer alerts for transactions, security, and announcements
8. `admin_users` - Admin metadata (`employee_id`, `department`, `designation`)
9. `audit_logs` - Security and operational audit trail
10. `bank_announcements` - Bank service announcements displayed to customers
11. `support_tickets` - Customer support requests persisted in MySQL

## Security Controls
- Passwords and ATM PINs hashed with BCrypt (`strength = 10`); never exposed in DTOs or Admin APIs
- Stateless JWT with token revocation (logout blacklist)
- Pessimistic DB row locking (`LockModeType.PESSIMISTIC_WRITE`) ordered by account ID to prevent deadlocks and race conditions
- Idempotency key enforcement to prevent duplicate transfers/withdrawals
- Rate limiting on auth, transfer, withdrawal, and ATM endpoints
- PIN attempt lockout (3 failed attempts -> 15-minute lock)
