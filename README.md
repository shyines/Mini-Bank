# MiniBank API & Architecture Overview
A project I had to do for AXON SOFT
## REST API Use Cases

### 1. Account Management
- **`POST /api/accounts`**: Create a new `CHECKING` or `SAVINGS` account. Validates IBAN format/checksum and ensures uniqueness.
- **`GET /api/accounts/{id}`**: Retrieve detailed information for a specific account.
- **`GET /api/accounts`**: List all accounts with built-in pagination.

### 2. Transfers & Payments
- **`POST /api/transfers`**: Execute a transfer between two accounts. Supports:
  - **Cross-currency**: Automatic conversion using predefined exchange rates.
  - **Idempotency**: Prevents duplicate processing via `idempotencyKey`.
  - **Validation**: Enforces SEPA rules, sufficient funds, and daily limits for savings accounts.
- **`GET /api/transfers/{id}`**: Retrieve details of a specific transfer.
- **`GET /api/transfers`**: List and filter transfers by IBAN or date range with pagination.

### 3. Transaction History
- **`GET /api/accounts/{id}/transactions`**: Retrieve the chronological ledger of an account. Includes `DEPOSIT`, `WITHDRAWAL`, `TRANSFER_IN`, and `TRANSFER_OUT` types.

### 4. Reference Data
- **`GET /api/exchange-rates`**: Retrieve current currency conversion rates (EUR, USD, GBP, RON).

---

## Architecture: Package Responsibilities

| Package | Responsibility |
| :--- | :--- |
| **`controller`** | Entry point for HTTP requests; handles routing, request validation, and mapping to services. |
| **`service`** | Core business logic layer; implements transfer rules, currency conversion, IBAN validation, and orchestration. |
| **`model`** | Domain entities (JPA) representing the database schema and business objects (`Account`, `Transfer`, `Transaction`). |
| **`repository`** | Data access layer using Spring Data JPA for CRUD operations and custom queries. |
| **`dto`** | Data Transfer Objects; defines the contract for request payloads and response bodies. |
| **`mapper`** | Logic for converting between internal domain entities and external DTOs. |
| **`exception`** | Custom business exceptions and the `GlobalExceptionHandler` for consistent error responses. |
