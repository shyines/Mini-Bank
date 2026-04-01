# MiniBank — Coding Challenge Specification

## Domain Overview

MiniBank is a simplified banking REST API. Your task is to implement it from scratch using the provided starter project.

The domain has three core concepts:

- **Accounts** — each account belongs to an owner, is identified by an IBAN, holds a balance, and is denominated in a single currency. Accounts are either CHECKING or SAVINGS.
- **Transfers** — a transfer moves funds from one account to another. It records the source IBAN, target IBAN, amount, and the timestamp when it was created.
- **Transactions** — each transfer produces per-account ledger entries. When a transfer executes, the source account gains a debit transaction and the target account gains a credit transaction. These are the transaction history entries returned by `GET /api/accounts/{accountId}/transactions`.

Understanding the relationship between transfers and transactions is important: a single transfer creates two transaction records (one on each side), and the transaction type depends on whether the bank account (ID 1) is involved.

## Technology Stack

This challenge uses Java 25, Spring Boot 4, Spring Data JPA, and an H2 in-memory database. The starter project is pre-configured with these dependencies.

For setup instructions and project structure details, see the starter project's `README.md` -- it will help you get running quickly.

---

## System Bank Account

A bank account with ID `1` and IBAN `RO49AAAA1B31007593840000` is pre-seeded at application startup. It serves as the system's funding source.

Key characteristics:

- **Unlimited funds** — transfers from the bank account never fail due to insufficient balance.
- **Funding user accounts** — to add money to a user account, create a transfer from the bank account (as `sourceIban`) to the user account (as `targetIban`). This is the only way to deposit funds into the system.
- **No ledger** — transactions involving the bank account are NOT recorded on the bank account's side. Only the user account's transaction history is updated. Specifically, the `counterpartyIban` field on those transactions is `null` (the bank account is the counterparty, but its IBAN is not exposed in the ledger).

---

## API Endpoints

All endpoints return errors with appropriate HTTP status codes (4xx). See Error Responses in Business Rules for the response format.

### 1. POST /api/accounts

Create a new bank account.

**Request body:**

```json
{
  "ownerName": "Alice Popescu",
  "iban": "RO49AAAA1B31007593840000",
  "currency": "EUR",
  "accountType": "CHECKING"
}
```

Fields:

- `ownerName` — required string
- `iban` — required string; must be a valid IBAN
- `currency` — one of `RON`, `EUR`, `USD`, `GBP`
- `accountType` — one of `CHECKING`, `SAVINGS`

**Success response:**

```json
{
  "id": 2,
  "ownerName": "Alice Popescu",
  "iban": "RO49AAAA1B31007593840000",
  "currency": "EUR",
  "accountType": "CHECKING",
  "balance": 0.00,
  "createdAt": "2026-02-26T10:00:00Z"
}
```

- `id` is a sequential Long, auto-generated
- `balance` starts at `0.00`
- `createdAt` is the account creation timestamp

---

### 2. GET /api/accounts/{accountId}

Retrieve a single account by its ID.

**Response:**

```json
{
  "id": 2,
  "ownerName": "Alice Popescu",
  "iban": "RO49AAAA1B31007593840000",
  "currency": "EUR",
  "accountType": "CHECKING",
  "balance": 250.00,
  "createdAt": "2026-02-26T10:00:00Z"
}
```

---

### 3. GET /api/accounts

List all accounts with pagination.

**Query parameters:**

- `page` — page index, zero-based (default: `0`)
- `size` — number of accounts per page (default: `10`)

**Response:**

```json
{
  "content": [
    {
      "id": 2,
      "ownerName": "Alice Popescu",
      "iban": "RO49AAAA1B31007593840000",
      "currency": "EUR",
      "accountType": "CHECKING",
      "balance": 250.00,
      "createdAt": "2026-02-26T10:00:00Z"
    }
  ],
  "totalElements": 5,
  "totalPages": 1,
  "number": 0,
  "size": 10
}
```

Pagination envelope fields:

- `content` — array of account objects on the current page
- `totalElements` — total number of accounts across all pages
- `totalPages` — total number of pages
- `number` — current page index (zero-based)
- `size` — page size used for this response

---

### 4. POST /api/transfers

Create a transfer between two accounts.

**Request body:**

```json
{
  "sourceIban": "RO49AAAA1B31007593840000",
  "targetIban": "RO86BCDE2A02345678901234",
  "amount": 500.00,
  "idempotencyKey": "txn-abc-001"
}
```

Fields:

- `sourceIban` — required string; IBAN of the account being debited
- `targetIban` — required string; IBAN of the account being credited
- `amount` — required positive decimal; in the source account's currency
- `idempotencyKey` — optional string; see the Idempotency section in Business Rules

**Success response (same-currency transfer):**

```json
{
  "id": 10,
  "sourceIban": "RO49AAAA1B31007593840000",
  "targetIban": "RO86BCDE2A02345678901234",
  "amount": 500.00,
  "currency": "EUR",
  "targetCurrency": "EUR",
  "exchangeRate": null,
  "convertedAmount": null,
  "idempotencyKey": "txn-abc-001",
  "createdAt": "2026-02-26T11:00:00Z"
}
```

For cross-currency transfers, `exchangeRate` and `convertedAmount` are populated (see Currency and Exchange Rates in Business Rules).

See [System Bank Account](https://internship.axonsoft.ro/#system-bank-account) above for the pre-seeded funding account.

---

### 5. GET /api/transfers/{transferId}

Retrieve a single transfer by its ID.

**Response:** Same shape as the POST /api/transfers success response.

```json
{
  "id": 10,
  "sourceIban": "RO49AAAA1B31007593840000",
  "targetIban": "RO86BCDE2A02345678901234",
  "amount": 500.00,
  "currency": "EUR",
  "targetCurrency": "EUR",
  "exchangeRate": null,
  "convertedAmount": null,
  "idempotencyKey": "txn-abc-001",
  "createdAt": "2026-02-26T11:00:00Z"
}
```

---

### 6. GET /api/transfers

List transfers with optional filters and pagination.

**Query parameters:**

- `iban` — optional string; filter transfers involving this IBAN (as source or target)
- `fromDate` — optional; ISO 8601 date-time; include transfers at or after this timestamp
- `toDate` — optional; ISO 8601 date-time; include transfers at or before this timestamp
- `page` — page index, zero-based (default: `0`)
- `size` — number of transfers per page (default: `10`)

**Response:**

```json
{
  "content": [
    {
      "id": 10,
      "sourceIban": "RO49AAAA1B31007593840000",
      "targetIban": "RO86BCDE2A02345678901234",
      "amount": 500.00,
      "currency": "EUR",
      "targetCurrency": "EUR",
      "exchangeRate": null,
      "convertedAmount": null,
      "idempotencyKey": "txn-abc-001",
      "createdAt": "2026-02-26T11:00:00Z"
    }
  ],
  "totalElements": 3,
  "totalPages": 1,
  "number": 0,
  "size": 10
}
```

---

### 7. GET /api/accounts/{accountId}/transactions

Retrieve the per-account transaction history for a single account, in chronological order.

**Query parameters:**

- `page` — page index, zero-based (default: `0`)
- `size` — number of transactions per page (default: `10`)

**Response:** A paginated envelope (same shape as GET /api/accounts) with a `content` array of transaction objects.

Each transaction object has the following fields:

|Field|Type|Description|
|---|---|---|
|`id`|Long|Unique transaction identifier|
|`timestamp`|Timestamp|When the transaction was recorded|
|`type`|String|One of `DEPOSIT`, `WITHDRAWAL`, `TRANSFER_IN`, `TRANSFER_OUT`|
|`amount`|Decimal|Amount in the account's currency|
|`currency`|String|Account currency at the time of the transaction|
|`balanceAfter`|Decimal|Account balance immediately after this transaction was applied|
|`counterpartyIban`|String|The other account's IBAN; null when the counterparty is the bank account (ID 1), for both DEPOSIT and WITHDRAWAL transactions|
|`transferId`|Long|Reference to the transfer that created this transaction|

Transaction types:

- `DEPOSIT` — funds received from the pre-seeded bank account (ID 1) into this account
- `WITHDRAWAL` — funds sent from this account to the pre-seeded bank account (ID 1)
- `TRANSFER_IN` — funds received from another non-bank account
- `TRANSFER_OUT` — funds sent to another non-bank account

#### Transaction Type Decision Matrix

Use the following table to determine which transaction type to record on each side of a transfer:

|Source Account|Target Account|Transaction on Source|Transaction on Target|
|---|---|---|---|
|Bank account (ID 1)|User account|(not recorded)|`DEPOSIT`|
|User account|Bank account (ID 1)|`WITHDRAWAL`|(not recorded)|
|User account A|User account B|`TRANSFER_OUT`|`TRANSFER_IN`|

The `counterpartyIban` field is `null` when the counterparty is the bank account (ID 1), for both DEPOSIT and WITHDRAWAL transactions.

---

### 8. GET /api/exchange-rates

Retrieve the current exchange rates used for currency conversion.

**Response:** An object mapping currency codes to their RON-equivalent rates. The rates are loaded from `exchange-rates.yml` at application startup.

Response fields:

- Each key is a currency code (`EUR`, `USD`, `GBP`, `RON`)
- Each value is a decimal representing the amount of RON equivalent to 1 unit of that currency
- `RON` itself has a rate of `1.00` (base currency)

The automated test suite will validate against the exact values in `exchange-rates.yml`. Do not modify those values.

---

## Business Rules

### IBAN Validation

Account IBANs must be valid IBANs. The IBAN must conform to the international standard for the account's country, including correct format and checksum. Accounts with invalid IBANs must not be created.

### IBAN Uniqueness

Each IBAN may only be associated with one account. Attempting to create an account with an IBAN that is already in use must be rejected with HTTP status `409 Conflict`.

### SEPA Transfers

Only transfers between accounts whose IBANs belong to SEPA member countries are allowed. If either the source or target IBAN belongs to a non-SEPA country, the transfer must not be created. You are responsible for knowing which countries are SEPA members.

### Account Types and Daily Limits

**CHECKING accounts:** No special restrictions beyond standard validations.

**SAVINGS accounts:** A daily outgoing transfer limit of 5,000 EUR equivalent applies. This limit aggregates all outgoing transfers from the account within a single calendar day.

- For a SAVINGS account denominated in EUR, the limit is 5,000 EUR.
- For a SAVINGS account denominated in another currency (RON, USD, GBP), the limit is calculated by converting the outgoing amount to its EUR equivalent using the current exchange rates, then summing across all outgoing transfers on that calendar day.
- A transfer that would cause the cumulative daily outgoing total to exceed 5,000 EUR equivalent must not be created.

**Example:** RON-denominated SAVINGS account, daily limit 5,000 EUR equivalent

```java
Transfer 1: Send 10,000 RON
  EUR equivalent = 10,000 / 4.97 = 2,012.07 EUR (HALF_EVEN rounding, scale 2)
  Cumulative daily total: 2,012.07 EUR -- under limit
  Result: Allowed

Transfer 2: Send 15,000 RON (same calendar day)
  EUR equivalent = 15,000 / 4.97 = 3,017.10 EUR (HALF_EVEN rounding, scale 2)
  Cumulative daily total: 2,012.07 + 3,017.10 = 5,029.17 EUR -- exceeds 5,000 EUR
  Result: Rejected
```

**Edge cases:**

- The daily limit resets at midnight (calendar day boundary).
- The limit applies per account, not per owner — two SAVINGS accounts owned by the same person each have independent 5,000 EUR daily limits.
- CHECKING accounts are not subject to daily limits.

### Currency and Exchange Rates

Supported currencies: `RON`, `EUR`, `USD`, `GBP`.

The base currency for all conversions is RON. When transferring between accounts with different currencies, the conversion formula is:

```undefined
convertedAmount = amount * (sourceToRON / targetToRON)
```

Where `sourceToRON` is the exchange rate of the source currency (RON per 1 unit), and `targetToRON` is the exchange rate of the target currency.

Example: transferring 100 EUR to a GBP account:

- sourceToRON = 4.97 (EUR rate from exchange-rates.yml)
- targetToRON = 5.73 (GBP rate from exchange-rates.yml)
- convertedAmount = 100 * (4.97 / 5.73) = 86.74 GBP

The pinned rates in `src/main/resources/exchange-rates.yml` are:

```undefined
EUR: 4.97   (1 EUR = 4.97 RON)
USD: 4.56   (1 USD = 4.56 RON)
GBP: 5.73   (1 GBP = 5.73 RON)
RON: 1.00   (base currency)
```

**Rounding:** All monetary amounts must use `BigDecimal` with `HALF_EVEN` rounding (banker's rounding) at scale 2. Do not use `float` or `double` for any monetary calculation.

For cross-currency transfers:

- `currency` in the transfer record reflects the source account's currency
- `exchangeRate` is the effective rate used (sourceToRON / targetToRON), rounded to scale 6 with HALF_EVEN
- `convertedAmount` is the amount credited to the target account, rounded to scale 2 with HALF_EVEN

### Concurrency

Handle concurrent access to accounts correctly. The system must be safe when multiple transfers involving the same account are processed simultaneously — for example, two simultaneous debits must not both succeed if the combined amount exceeds the available balance.

The implementation strategy is your choice.

### Idempotency

Support idempotency keys for duplicate transfer prevention. When a POST /api/transfers request includes an `idempotencyKey`, a subsequent request with the same key must return the original transfer response without creating a new transfer or modifying any balances.

The implementation strategy is your choice.

### Insufficient Funds

An account balance must never go negative. Transfers that would bring a source account balance below zero must not be created.

### Error Responses

All error responses use the following shape:

```json
{"status": "REJECTED", "message": "descriptive text"}
```

Fields:

- `status` — always `"REJECTED"` for error responses
- `message` — human-readable description of the error

Use appropriate HTTP status codes following standard HTTP semantics (e.g., 400 for validation errors, 404 for not found, 409 for business rule conflicts).

Requests that fail validation or violate business rules do not create or modify any resources. Only successful operations are stored and returned.

---

## Build Environment

Your submission is compiled and tested in an **offline** environment with no network access. The starter dependencies are always available. The following additional libraries are also pre-installed — you may add any of them to your `pom.xml` without specifying a version (managed by the Spring Boot 4.0.3 BOM unless noted):

**Spring Boot Starters**

|Artifact|Scope|
|---|---|
|`spring-boot-starter-test`|test|
|`spring-boot-starter-validation`|compile|
|`spring-boot-starter-webmvc`|compile|
|`spring-boot-starter-security`|compile|
|`spring-boot-starter-cache`|compile|
|`spring-boot-starter-aop`|compile|
|`spring-boot-devtools`|provided|

**Utility Libraries**

|Library|Maven Coordinates|Version|
|---|---|---|
|Apache Commons Lang|`org.apache.commons:commons-lang3`|BOM|
|Apache Commons IO|`commons-io:commons-io`|2.18.0|
|Apache Commons Text|`org.apache.commons:commons-text`|1.13.0|
|Apache Commons Collections|`org.apache.commons:commons-collections4`|4.5.0|
|Apache Commons Validator|`commons-validator:commons-validator`|1.9.0|
|Google Guava|`com.google.guava:guava`|33.4.0-jre|
|Gson|`com.google.code.gson:gson`|2.11.0|

**Code Generation & Mapping**

|Library|Maven Coordinates|Version|
|---|---|---|
|Lombok|`org.projectlombok:lombok`|BOM|
|MapStruct|`org.mapstruct:mapstruct`|1.6.3|
|MapStruct Processor|`org.mapstruct:mapstruct-processor`|1.6.3|
|ModelMapper|`org.modelmapper:modelmapper`|3.2.2|

**Validation**

|Library|Maven Coordinates|Version|
|---|---|---|
|Jakarta Validation API|`jakarta.validation:jakarta.validation-api`|BOM|
|Hibernate Validator|`org.hibernate.validator:hibernate-validator`|BOM|

> **Important:** The build environment has no network access. If you add a dependency not listed above, your build will fail and functional tests will score zero.

---

## Submission Instructions

Submit your implementation as a ZIP archive through the evaluation platform before the deadline shown on your dashboard. Your submission will be evaluated automatically by a test suite. You are encouraged to use any tools, including AI assistants.

### ZIP structure

The evaluator locates the shallowest `pom.xml` in the archive and uses its parent directory as the project root. `pom.xml` and `src/` must be at the top level — no extra wrapper folders.

**Correct:**

```undefined
my-submission.zip
├── pom.xml
└── src/
    └── ...
```

**Incorrect** — extra nesting (build fails, scores zero):

```undefined
my-submission.zip
└── minibank-starter/
    ├── pom.xml    ← too deep
    └── src/
        └── ...
```

### What to include

Include only source code and project configuration files. Do **not** include:

- Compiled artifacts: `.jar`, `.class`, `.war`
- Build output: `target/`, `build/`, `out/`
- IDE configuration: `.idea/`, `.vscode/`, `*.iml`
- Dependency directories: `node_modules/`, `.gradle/`
- OS-generated files: `.DS_Store`, `Thumbs.db`

The maximum allowed archive size is **1 MB**. Archives exceeding this limit are rejected on upload.