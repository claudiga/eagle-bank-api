# Eagle Bank API

A REST API for a fictional bank, built as a take-home exercise.

## Tech stack

- **Java 21** / **Spring Boot 4** / **Gradle 9**
- **Spring Security 6** — stateless JWT bearer authentication (JJWT 0.12.6, HS256)
- **Spring Data JPA** — H2 in-memory database (auto-creates schema on startup)
- **Bean Validation** — request validation via `jakarta.validation`
- **Lombok** — boilerplate reduction on test classes (`@RequiredArgsConstructor`)
- **Cucumber 7 + cucumber-spring** — BDD acceptance tests

The OpenAPI spec lives at [`src/main/resources/openapi.yaml`](src/main/resources/openapi.yaml). The take-home brief asked us to update it with the auth endpoint we added — the `/v1/auth/login` path, `LoginRequest`/`LoginResponse` schemas, and the `password` field on `CreateUserRequest` are all reflected there.

## Running the application

```bash
./gradlew bootRun
```

The API starts on `http://localhost:8080`. The H2 database is recreated fresh on every start.

## Running the tests

Tests are split across three Gradle source sets so each layer can be exercised in isolation:

```bash
./gradlew test              # unit tests only (Mockito, no Spring context)
./gradlew integrationTest   # Spring Boot + MockMvc controller tests
./gradlew bddTest           # Cucumber BDD acceptance scenarios
./gradlew check             # all three (also wired into ./gradlew build)
```

Reports land under `build/reports/tests/<task>/index.html`; the Cucumber HTML report is at `build/reports/cucumber/index.html`.

Source set layout:

```
src/test/java          → unit tests              (~24 tests)
src/integrationTest/java → @SpringBootTest IT    (~41 tests)
src/bddTest/java       → Cucumber step defs      (~38 scenarios)
src/bddTest/resources/org/eagle/*.feature → Gherkin scenarios
```

## API overview

All endpoints except `POST /v1/users` and `POST /v1/auth/login` require a `Authorization: Bearer <token>` header.

### Authentication

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/v1/auth/login` | Returns a JWT on valid credentials |

### Users

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/v1/users` | Create a user |
| `GET` | `/v1/users/{userId}` | Fetch your own user details |
| `PATCH` | `/v1/users/{userId}` | Update your own user details |
| `DELETE` | `/v1/users/{userId}` | Delete your own user (409 if you have accounts) |

### Accounts

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/v1/accounts` | Create a bank account |
| `GET` | `/v1/accounts` | List your bank accounts |
| `GET` | `/v1/accounts/{accountNumber}` | Fetch a bank account |
| `PATCH` | `/v1/accounts/{accountNumber}` | Update a bank account |
| `DELETE` | `/v1/accounts/{accountNumber}` | Delete a bank account |

### Transactions

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/v1/accounts/{accountNumber}/transactions` | Create a deposit or withdrawal |
| `GET` | `/v1/accounts/{accountNumber}/transactions` | List transactions on an account |

## Quick smoke test

```bash
# Register
curl -s -X POST localhost:8080/v1/users \
  -H 'Content-Type: application/json' \
  -d '{
    "name":"Alice",
    "email":"alice@example.com",
    "password":"hunter2hunter2",
    "phoneNumber":"+447700900000",
    "address":{"line1":"1 Main St","town":"London","county":"Greater London","postcode":"SW1A 1AA"}
  }'

# Login → grab token
TOKEN=$(curl -s -X POST localhost:8080/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"alice@example.com","password":"hunter2hunter2"}' \
  | grep -o '"token":"[^"]*"' | cut -d'"' -f4)

# Create account
curl -s -X POST localhost:8080/v1/accounts \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Current Account","accountType":"personal"}' | python3 -m json.tool

# Deposit
AN=01XXXXXX  # replace with accountNumber from above
curl -s -X POST localhost:8080/v1/accounts/$AN/transactions \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"amount":500.00,"currency":"GBP","type":"deposit"}' | python3 -m json.tool
```

## Design notes

### Dual-ID entity pattern
Every entity carries two identifiers:
- An internal `Long id` — the JPA primary key, used only for FK joins. Never exposed in the API.
- A public string ID (`userId` / `accountNumber` / `transactionId`) — generated on creation, immutable, returned in all API responses.

This means the database FK relationships use the efficient integer PK while the API never leaks surrogate keys.

### JWT
The token subject is the public `userId`. The `JwtAuthenticationFilter` validates the token on every request and sets the Spring Security principal to that userId, which controllers access via `auth.getName()`.

### Ownership checks
Every mutating or read endpoint that touches a specific resource checks that the authenticated user owns it. The pattern:
1. Fetch by public ID → 404 if not found
2. Check `resource.getOwner().getId().equals(auth.getName())` → 403 if mismatch

### Monetary amounts
`BigDecimal` with `precision=10, scale=2`. Balance is updated atomically inside the same `@Transactional` boundary as the transaction record insert.

### Anti-enumeration
`POST /v1/users` with a duplicate email returns a generic `400 Bad Request` with an empty `details` array — no field reference that would reveal the email is already registered.
