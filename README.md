# AI-Powered E-Bookstore

> **Capstone Project:** AI Specialist Cloud Full Stack  
> **Stack:** Java 21 · Spring Boot 3.3.x · PostgreSQL 16 · Flyway 10.x · OpenAPI 3

A RESTful e-bookstore backend with AI-powered recommendations, JWT authentication, role-based access control, cart/order management, gift-points ledger, ebook access grants, and a mock payment layer.

---

## Table of Contents

1. [Prerequisites](#prerequisites)
2. [Local Setup](#local-setup)
3. [Environment Variables](#environment-variables)
4. [Running the Application](#running-the-application)
5. [Running Tests](#running-tests)
6. [API Documentation](#api-documentation)
7. [Health Check](#health-check)
8. [Database Migrations](#database-migrations)
9. [Project Structure](#project-structure)

---

## Prerequisites

| Tool | Minimum version |
|---|---|
| Java (JDK) | 21 |
| Maven | 3.9.x |
| PostgreSQL | 16 |
| (Optional) Docker | 24+ — for running Postgres in a container |

---

## Local Setup

### 1 — Clone the repository

```bash
git clone https://github.com/<your-org>/ai-specialist-ebookstore-capstone.git
cd ai-specialist-ebookstore-capstone
```

### 2 — Create the development database

**Using `psql` directly:**

```bash
psql -U postgres -c "CREATE DATABASE ebookstore_dev;"
psql -U postgres -c "CREATE USER ebookstore WITH PASSWORD 'change_me';"
psql -U postgres -c "GRANT ALL PRIVILEGES ON DATABASE ebookstore_dev TO ebookstore;"
```

**Or with Docker:**

```bash
docker run -d \
  --name ebookstore-postgres \
  -e POSTGRES_DB=ebookstore_dev \
  -e POSTGRES_USER=ebookstore \
  -e POSTGRES_PASSWORD=change_me \
  -p 5432:5432 \
  postgres:16-alpine
```

### 3 — Configure environment variables

```bash
cp .env.example .env
# Edit .env and fill in DB_PASSWORD and JWT_SECRET
```

> ⚠️ Never commit the `.env` file. It is listed in `.gitignore`.

---

## Environment Variables

| Variable | Required | Default | Description |
|---|---|---|---|
| `DB_URL` | ✅ | — | JDBC URL, e.g. `jdbc:postgresql://localhost:5432/ebookstore_dev` |
| `DB_USERNAME` | ✅ | — | PostgreSQL username |
| `DB_PASSWORD` | ✅ | — | PostgreSQL password |
| `JWT_SECRET` | ✅ | — | 256-bit+ hex secret for signing JWTs. Generate: `openssl rand -hex 64` |
| `JWT_ACCESS_EXPIRY_MS` | ❌ | `900000` (15 min) | Access-token lifetime in milliseconds |
| `JWT_REFRESH_EXPIRY_MS` | ❌ | `604800000` (7 days) | Refresh-token lifetime in milliseconds |
| `SPRING_PROFILES_ACTIVE` | ❌ | `dev` | Active Spring profile |

---

## Running the Application

Export the environment variables from your `.env` file, then start the app:

```bash
# Export variables (bash/zsh)
set -a && source .env && set +a

# Start the application
./mvnw spring-boot:run
```

The server listens on **http://localhost:8080** by default.

On first startup, Flyway automatically runs all 16 migration scripts (`V1` → `V16`), creating the full schema and seeding sample data.

---

## Running Tests

The test suite uses an in-memory **H2** database (PostgreSQL compatibility mode). No running database is required.

```bash
./mvnw test
```

Run with verbose output:

```bash
./mvnw test -pl . -Dsurefire.failIfNoSpecifiedTests=false
```

---

## API Documentation

| Interface | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

---

## Health Check

| Endpoint | Description |
|---|---|
| `GET /api/health` | Lightweight app liveness check (returns `{"status":"UP"}`) |
| `GET /actuator/health` | Spring Actuator full health with datasource details |
| `GET /actuator/info` | Build/application info |

Example response from `/api/health`:

```json
{
  "status": "UP",
  "service": "ai-ebookstore",
  "timestamp": "2025-01-01T00:00:00Z"
}
```

---

## Database Migrations

Migrations live in [`src/main/resources/db/migration/`](src/main/resources/db/migration/) and follow the Flyway naming convention `V{n}__{description}.sql`.

| Version | Description |
|---|---|
| V1 | `users` |
| V2 | `user_addresses` |
| V3 | `refresh_tokens` |
| V4 | `authors` |
| V5 | `categories` |
| V6 | `books` |
| V7 | `inventory` |
| V8 | `carts` + `cart_items` |
| V9 | `orders` |
| V10 | `order_items` |
| V11 | `payment_transactions` |
| V12 | `gift_point_transactions` |
| V13 | `reviews` |
| V14 | `ebook_access` |
| V15 | `ai_recommendation_logs` |
| V16 | Seed data (admin user, 5 authors, 5 categories, 5 books, inventory) |

---

## Project Structure

```
ai-specialist-ebookstore-capstone/
├── docs/
│   └── PROJECT_DESIGN.md          ← approved design reference
├── src/
│   ├── main/
│   │   ├── java/com/ebookstore/
│   │   │   ├── EbookstoreApplication.java
│   │   │   └── health/
│   │   │       └── HealthController.java
│   │   └── resources/
│   │       ├── application.yml     ← base config (env-var-driven)
│   │       ├── application-dev.yml ← dev profile overrides
│   │       └── db/migration/       ← Flyway scripts V1–V16
│   └── test/
│       └── java/com/ebookstore/
│           └── EbookstoreApplicationTests.java
├── .env.example                    ← copy to .env and fill in secrets
├── .gitignore
├── pom.xml
└── README.md
```

---

## Seed Credentials

The `V16` migration inserts a default admin account:

| Field | Value |
|---|---|
| Email | `admin@ebookstore.com` |
| Password | `Admin@1234` |
| Role | `ADMIN` |

> Change the admin password immediately in production.

---

## Design Reference

Full design specification: [`docs/PROJECT_DESIGN.md`](docs/PROJECT_DESIGN.md)
