# AI-Powered E-Bookstore

A RESTful e-bookstore backend built with **Java 17 · Spring Boot 3.3.5 · PostgreSQL 16**.  
Implements authentication, catalog browsing, shopping cart, order management, gift points, ebook access, reviews, rule-based AI recommendations, and an admin API.

---

## Table of Contents

1. [Technology Stack](#technology-stack)
2. [Prerequisites](#prerequisites)
3. [Database Setup (PostgreSQL)](#database-setup-postgresql)
4. [Configuration](#configuration)
5. [Running the Application](#running-the-application)
6. [Running Tests](#running-tests)
7. [API Overview](#api-overview)
8. [API Testing with curl](#api-testing-with-curl)
9. [Known Limitations](#known-limitations)

---

## Technology Stack

| Component      | Technology                    | Version  |
|----------------|-------------------------------|----------|
| Language       | Java                          | 17 (LTS) |
| Framework      | Spring Boot                   | 3.3.5    |
| ORM            | Spring Data JPA + Hibernate   | 6.x      |
| Database       | PostgreSQL                    | 16       |
| Migrations     | Flyway                        | 10.x     |
| Security       | Spring Security 6 + JJWT      | 0.12.6   |
| API Docs       | SpringDoc OpenAPI 3           | 2.6.0    |
| Validation     | Jakarta Bean Validation       | 3.x      |
| Build          | Apache Maven                  | 3.9.x    |
| Test DB        | H2 (in-memory, test scope)    | 2.x      |

---

## Prerequisites

- **JDK 17** (or 21) — `java -version` must show 17+
- **Maven 3.9+** — `mvn -version`
- **PostgreSQL 16** — running locally or accessible remotely

---

## Database Setup (PostgreSQL)

```sql
-- Connect as a superuser (e.g. psql -U postgres) and run:

CREATE USER ebookstore_user WITH PASSWORD 'ebookstore_pass';
CREATE DATABASE ebookstore OWNER ebookstore_user;
GRANT ALL PRIVILEGES ON DATABASE ebookstore TO ebookstore_user;
```

Flyway runs all migration scripts automatically on startup.
Migration `V16` inserts 5 sample authors, categories, books, and inventory rows.

> **Admin account bootstrap:**
> There is no hardcoded admin password.  On every startup `AdminBootstrapService`
> reads the `ADMIN_EMAIL` and `ADMIN_PASSWORD` environment variables, hashes the
> password with BCrypt(12), and creates the admin account only if it does not
> already exist.  The application **refuses to start** if either variable is
> missing or blank.  See [Configuration](#configuration) below.

---

## Configuration

All sensitive values are injected through environment variables. No secrets are hard-coded in source files.

### Required environment variables

| Variable          | Example value                                 | Description                                        |
|-------------------|-----------------------------------------------|----------------------------------------------------|
| `DB_URL`          | `jdbc:postgresql://localhost:5432/ebookstore` | JDBC connection URL                                |
| `DB_USERNAME`     | `ebookstore_user`                             | Database username                                  |
| `DB_PASSWORD`     | `ebookstore_pass`                             | Database password                                  |
| `JWT_SECRET`      | `<at-least-256-bit-random-string>`            | HS256 signing key for JWT tokens                   |
| `ADMIN_EMAIL`     | `admin@yourdomain.com`                        | Email address for the bootstrapped admin account   |
| `ADMIN_PASSWORD`  | `<strong-password>`                           | Plaintext password — hashed with BCrypt(12) at startup; never logged |

### Optional environment variables (with defaults)

| Variable                    | Default     | Description                                 |
|-----------------------------|-------------|---------------------------------------------|
| `SPRING_PROFILES_ACTIVE`    | `dev`       | Active Spring profile                       |
| `JWT_ACCESS_EXPIRY_MS`      | `900000`    | Access token lifespan in ms (15 min)        |
| `JWT_REFRESH_EXPIRY_MS`     | `604800000` | Refresh token lifespan in ms (7 days)       |
| `PAYMENT_SIMULATE_FAILURE`  | `false`     | Set `true` to force payment failure in mock |

### Setting environment variables (Unix/macOS)

```bash
export DB_URL="jdbc:postgresql://localhost:5432/ebookstore"
export DB_USERNAME="ebookstore_user"
export DB_PASSWORD="ebookstore_pass"
export JWT_SECRET="replace-with-a-random-256-bit-or-longer-secret-key"
export ADMIN_EMAIL="admin@yourdomain.com"
export ADMIN_PASSWORD="$(openssl rand -base64 24)"   # generate a random password
```

> **Security note:** `ADMIN_PASSWORD` is only needed on the first startup (or
> when you want to provision a new admin email).  After the account is created
> you can unset it.  The BCrypt hash is persisted in the database; the plaintext
> is never stored anywhere.

---

## Running the Application

```bash
# 1. Clone / navigate to the project
cd ai-specialist-ebookstore-capstone

# 2. Set environment variables (see above)

# 3. Build and run
mvn spring-boot:run

# Or build the JAR and run it
mvn clean package -DskipTests
java -jar target/ai-ebookstore-0.0.1-SNAPSHOT.jar
```

The application starts on **http://localhost:8080**.

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs
- **Health check:** http://localhost:8080/api/health

---

## Running Tests

Tests use an H2 in-memory database with Flyway disabled and `ddl-auto=create-drop`.  
No PostgreSQL connection is required.

```bash
# Run all tests
mvn test

# Run a specific test class
mvn test -Dtest=RecommendationServiceTest

# Full clean build including tests
mvn clean verify
```

**Expected result:** `Tests run: 174+, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`

> Tests use an isolated H2 in-memory database per test class.  The admin
> bootstrap runs with safe test-only credentials defined in
> `src/test/resources/application-test.yml` — no `ADMIN_EMAIL` / `ADMIN_PASSWORD`
> environment variables are required during testing.

---

## API Overview

**Base URL:** `http://localhost:8080`  
**Total endpoints:** 53  
**Authentication:** Bearer JWT token (except public endpoints)

### Auth — `/api/auth`
| Method | Path               | Auth     | Description                        |
|--------|--------------------|----------|------------------------------------|
| POST   | `/register`        | Public   | Register new customer account      |
| POST   | `/login`           | Public   | Login; returns access+refresh tokens |
| POST   | `/refresh`         | Public   | Issue new access token             |
| POST   | `/logout`          | Bearer   | Revoke refresh token               |

### Users — `/api/users`
| Method | Path                           | Auth     | Description               |
|--------|--------------------------------|----------|---------------------------|
| GET    | `/me`                          | CUSTOMER | Own profile + gift balance |
| PUT    | `/me`                          | CUSTOMER | Update name or password   |
| GET    | `/me/addresses`                | CUSTOMER | List addresses             |
| POST   | `/me/addresses`                | CUSTOMER | Add address                |
| PUT    | `/me/addresses/{id}`           | CUSTOMER | Update address             |
| DELETE | `/me/addresses/{id}`           | CUSTOMER | Delete address             |
| PUT    | `/me/addresses/{id}/default`   | CUSTOMER | Set default billing address |

### Books — `/api/books` (public)
| Method | Path           | Description                              |
|--------|----------------|------------------------------------------|
| GET    | `/`            | Paginated list with filters              |
| GET    | `/search`      | Full-text search by title/author/description |
| GET    | `/{id}`        | Book detail with rating summary          |
| GET    | `/{id}/reviews`| Paginated reviews for a book             |

### Cart — `/api/cart` (CUSTOMER)
`GET /`, `POST /items`, `PUT /items/{itemId}`, `DELETE /items/{itemId}`, `DELETE /`

### Orders — `/api/orders` (CUSTOMER)
`POST /`, `GET /`, `GET /{id}`, `POST /{id}/cancel`, `POST /{id}/reorder`

### My Library — `/api/my-library` (CUSTOMER)
`GET /`, `GET /{bookId}/download`

### Reviews — mixed auth
`POST /api/books/{bookId}/reviews` (CUSTOMER), `PUT /api/reviews/{id}` (CUSTOMER), `DELETE /api/reviews/{id}` (CUSTOMER)

### Gift Points — `/api/gift-points` (CUSTOMER)
`GET /balance`, `GET /transactions`

### AI Recommendations — `/api/ai`
| Method | Path                    | Auth     | Description                               |
|--------|-------------------------|----------|-------------------------------------------|
| GET    | `/recommendations`      | CUSTOMER | Personalised recommendations (order history) |
| POST   | `/recommendations`      | CUSTOMER | Same with optional hint + limit override  |
| GET    | `/similar/{bookId}`     | Public   | Books similar to a given book             |
| POST   | `/search`               | Public   | Full-text search via AI endpoint          |

### Admin — `/api/admin` (ADMIN role required)
Book CRUD, inventory management, author/category management, order status advancement, force-cancel any order, user enable/disable, gift-points adjustment.

---

## API Testing with curl

Replace `TOKEN` with the value from `/api/auth/login`.

### Register and login
```bash
curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Alice Smith","email":"alice@example.com","password":"Secret1!"}'

curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"Secret1!"}' | jq .
# → { "accessToken": "eyJ...", "refreshToken": "...", "expiresIn": 900 }
```

### Browse books (public)
```bash
curl -s "http://localhost:8080/api/books?page=0&size=5" | jq '.content[].title'
curl -s "http://localhost:8080/api/books/search?q=dune" | jq '.content[].title'
```

### Add to cart and place order
```bash
export TOKEN="<accessToken from login>"
export BOOK_ID="dddddddd-0000-0000-0000-000000000003"   # Dune

# Add address (required for checkout)
curl -s -X POST http://localhost:8080/api/users/me/addresses \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"addressType":"BILLING","fullName":"Alice Smith","addressLine1":"1 Main St",
       "city":"Springfield","postalCode":"62701","country":"US"}' | jq .

export ADDRESS_ID=$(curl -s http://localhost:8080/api/users/me/addresses \
  -H "Authorization: Bearer $TOKEN" | jq -r '.[0].id')

# Add book to cart
curl -s -X POST http://localhost:8080/api/cart/items \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"bookId\":\"$BOOK_ID\",\"quantity\":1}" | jq .

# Place order
curl -s -X POST http://localhost:8080/api/orders \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"paymentMethod\":\"CREDIT_CARD\",\"giftPointsToRedeem\":0,
       \"billingAddressId\":\"$ADDRESS_ID\"}" | jq .
```

### AI Recommendations
```bash
# Personalised (requires auth)
curl -s http://localhost:8080/api/ai/recommendations \
  -H "Authorization: Bearer $TOKEN" | jq '{strategy:.strategy, count:.books|length}'

# Similar books (public)
curl -s "http://localhost:8080/api/ai/similar/$BOOK_ID" | jq '{strategy:.strategy, count:.books|length}'
```

### Admin operations (login as admin first)
```bash
# Replace with the ADMIN_EMAIL and ADMIN_PASSWORD you set in your environment
export ADMIN_TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"<ADMIN_EMAIL>","password":"<ADMIN_PASSWORD>"}' | jq -r '.accessToken')

# Create a book
curl -s -X POST http://localhost:8080/api/admin/books \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"New Book","isbn":"978-0-00-000099-9","price":14.99,
       "authorId":"bbbbbbbb-0000-0000-0000-000000000001",
       "categoryId":"cccccccc-0000-0000-0000-000000000003"}' | jq .

# Advance order status
curl -s -X PUT "http://localhost:8080/api/admin/orders/{orderId}/status" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"status":"CONFIRMED"}' | jq .
```

---

## Known Limitations

| # | Limitation | Detail |
|---|-----------|--------|
| 1 | **Mock payment only** | `MockPaymentService` always succeeds. No live gateway. Set `PAYMENT_SIMULATE_FAILURE=true` to test failure path. |
| 2 | **Rule-based AI** | Recommendations use purchase-history signals (category/author frequency), not a live AI model. No external API key required. |
| 3 | **Static download URLs** | `ebook_access.download_url` is set from `books.download_file_url` (seed data uses `https://example.com/ebooks/*.epub`). No S3/signed URL generation. |
| 4 | **No email notifications** | Per design §9 assumption 2: users are active immediately on registration; no order confirmation emails. |
| 5 | **H2 for tests only** | All automated tests run against H2 in-memory. PostgreSQL integration is validated only by running the application against a live database. |
| 6 | **Admin user list** | `GET /api/admin/users` and `GET /api/admin/users/{id}` are fully implemented in `AdminController` (Phase 3, endpoints #47–#48). |
