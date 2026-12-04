# Wallet API

A small, transactional wallet REST API built with Java 17, Spring Boot, JDBC and H2.

## Requirements
- Java 17+
- Maven 3.8+ (or use your IDE's Maven support)

## Run
```bash
mvn spring-boot:run
```
The API starts at `http://localhost:8080`. H2 persists data in `./data/walletdb`.

## Test
```bash
mvn test
```

## API

All amounts are integer **paise**. For example, ₹125.50 is `12550`.

### Create account
```bash
curl -X POST http://localhost:8080/api/v1/accounts \
  -H "Content-Type: application/json" \
  -d '{"ownerName":"Alice"}'
```

### Deposit
```bash
curl -X POST http://localhost:8080/api/v1/accounts/ACCOUNT_ID/deposits \
  -H "Content-Type: application/json" \
  -d '{"amountPaise":10000}'
```

### Read balance
```bash
curl http://localhost:8080/api/v1/accounts/ACCOUNT_ID/balance
```

### Transfer
```bash
curl -X POST http://localhost:8080/api/v1/transfers \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: transfer-001" \
  -d '{"fromAccountId":"SOURCE_ID","toAccountId":"DESTINATION_ID","amountPaise":2500}'
```

A transfer returns `201` with `status=COMPLETED`. Insufficient funds return `409` and do not change either balance. Reusing an idempotency key with the same payload returns the original transfer result; using it with a different payload returns `409`.

## Correctness notes
- A transfer runs in one database transaction: both balance updates and the transfer record commit together, or all roll back.
- Both account rows are locked with `SELECT ... FOR UPDATE` in sorted ID order. This serializes competing transfers involving the same accounts and reduces deadlock risk.
- Database constraints prevent negative balances and non-positive transfer amounts.
- The idempotency key has a database uniqueness constraint. The key record is inserted in the same transaction as the transfer, so a failed transfer does not reserve the key.
- The H2 file database keeps account and transfer data across application restarts.

## Project structure
- `api`: HTTP controllers and request/response models
- `service`: account operations and transactional transfer workflow
- `error`: consistent API error responses
- `resources/schema.sql`: database schema and constraints
- `test`: success, insufficient-funds, idempotency and concurrent-transfer tests

## One thing I'd change next
For production, I would replace the embedded H2 database with PostgreSQL, add authentication/authorization and audit metadata, and introduce database migrations (Flyway). I would also add API-level integration tests for malformed requests and operational health/metrics.
