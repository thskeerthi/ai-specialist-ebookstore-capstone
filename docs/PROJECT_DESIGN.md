# AI-Powered E-Bookstore — Final Approved Design

> **Capstone Project:** AI Specialist Cloud Full Stack Capstone  
> **Project Name:** AI-Powered E-Bookstore  
> **Status:** Approved Design — Pre-Implementation  
> **Stack:** Java 21 · Spring Boot 3.x · PostgreSQL 16 · OpenAPI 3

---

## Table of Contents

1. [Application Architecture](#1-application-architecture)
2. [Database Entities and Relationships](#2-database-entities-and-relationships)
3. [Flyway Migration Sequence](#3-flyway-migration-sequence)
4. [REST API Endpoints](#4-rest-api-endpoints)
5. [Authentication and Authorization](#5-authentication-and-authorization)
6. [Business Workflows](#6-business-workflows)
7. [AI Integration](#7-ai-integration)
8. [Technology Stack and Project Structure](#8-technology-stack-and-project-structure)
9. [Assumptions and Limitations](#9-assumptions-and-limitations)

---

## 1. Application Architecture

### 1.1 Layered Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                     External Clients                        │
│          REST Client · Swagger UI · Mobile / Web App        │
└───────────────────────┬─────────────────────────────────────┘
                        │ HTTPS + Bearer JWT
┌───────────────────────▼─────────────────────────────────────┐
│                  Spring Boot 3.x (Java 21)                  │
│                                                             │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  Security Layer  (JwtAuthenticationFilter + RBAC)    │   │
│  └──────────────────────────┬───────────────────────────┘   │
│                             │                               │
│  ┌──────────────────────────▼───────────────────────────┐   │
│  │  Controller Layer  (@RestController + OpenAPI Docs)  │   │
│  │  Auth · User · Book · Cart · Order · Review · AI     │   │
│  │  GiftPoints · MyLibrary · Admin                      │   │
│  └──────────────────────────┬───────────────────────────┘   │
│                             │                               │
│  ┌──────────────────────────▼───────────────────────────┐   │
│  │  Service Layer  (Business Logic + Transactions)       │   │
│  │  AuthService · BookService · CartService             │   │
│  │  OrderService · CancellationService                  │   │
│  │  GiftPointsService · EbookAccessService              │   │
│  │  AIRecommendationService · MockPaymentService        │   │
│  └──────────────────────────┬───────────────────────────┘   │
│                             │                               │
│  ┌──────────────────────────▼───────────────────────────┐   │
│  │  Repository Layer  (Spring Data JPA Repositories)    │   │
│  └──────────────────────────┬───────────────────────────┘   │
│                             │                               │
│  ┌──────────────────────────▼───────────────────────────┐   │
│  │  Infrastructure                                       │   │
│  │  Flyway Migrations · SpringDoc OpenAPI               │   │
│  │  GlobalExceptionHandler · Scheduler (cancellation)  │   │
│  └──────────────────────────┬───────────────────────────┘   │
└───────────────────────────────────────────────────────────  │
                                                              │
┌─────────────────────────────▼───────────────────────────────┐
│                    PostgreSQL 16                             │
└─────────────────────────────────────────────────────────────┘
                             │
                  (AI module only)
┌─────────────────────────────▼───────────────────────────────┐
│          AI Backend  (IBM watsonx / OpenAI API)             │
│          MockAIService — used for local dev / test          │
└─────────────────────────────────────────────────────────────┘
```

### 1.2 Module Breakdown

| Module | Package | Responsibility |
|---|---|---|
| `auth` | `com.ebookstore.auth` | Registration, login, JWT issuance, refresh, logout |
| `user` | `com.ebookstore.user` | Profile management, address book |
| `catalog/book` | `com.ebookstore.catalog.book` | Book CRUD, search, pagination, rating summary |
| `catalog/author` | `com.ebookstore.catalog.author` | Author management |
| `catalog/category` | `com.ebookstore.catalog.category` | Category management |
| `inventory` | `com.ebookstore.inventory` | Stock tracking, decrement on order, restore on cancel |
| `cart` | `com.ebookstore.cart` | Persistent cart per user, line item management |
| `order` | `com.ebookstore.order` | Order placement, status lifecycle, 48h cancellation |
| `payment` | `com.ebookstore.payment` | Payment abstraction + mock implementation |
| `giftpoints` | `com.ebookstore.giftpoints` | Points ledger, earn/redeem/refund logic |
| `review` | `com.ebookstore.review` | Ratings, comments, one-per-user-per-book |
| `library` | `com.ebookstore.library` | Ebook access grants and download tracking |
| `ai` | `com.ebookstore.ai` | Recommendations, similar books, natural-language search |
| `admin` | `com.ebookstore.admin` | Admin-only endpoints (delegates to other services) |
| `common` | `com.ebookstore.common` | Exceptions, error responses, pagination wrappers, utilities |
| `config` | `com.ebookstore.config` | SecurityConfig, OpenApiConfig, JacksonConfig, SchedulerConfig |

---

## 2. Database Entities and Relationships

### 2.1 Entity Relationship Overview

```
USERS ──────────────────────────────────────────────────────┐
  │  has many REFRESH_TOKENS                                 │
  │  has many USER_ADDRESSES                                 │
  │  has one  CART ──▶ has many CART_ITEMS ──▶ BOOKS        │
  │  has many ORDERS ─▶ has many ORDER_ITEMS ──▶ BOOKS      │
  │                 └─▶ has many PAYMENT_TRANSACTIONS        │
  │                 └─▶ has many GIFT_POINT_TRANSACTIONS     │
  │                 └─▶ has many EBOOK_ACCESS ──▶ BOOKS      │
  │  has many REVIEWS ──▶ BOOKS                              │
  │  has many GIFT_POINT_TRANSACTIONS                        │
  │  has many EBOOK_ACCESS                                   │
  └────────────────────────────────────────────────────────┘

AUTHORS ──▶ BOOKS ◀── CATEGORIES
BOOKS ──▶ INVENTORY  (1:1)
```

### 2.2 Complete Entity Definitions

---

#### `users`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK, DEFAULT `gen_random_uuid()` |
| `email` | VARCHAR(255) | UNIQUE NOT NULL |
| `password_hash` | VARCHAR(255) | NOT NULL |
| `full_name` | VARCHAR(255) | NOT NULL |
| `role` | VARCHAR(20) | NOT NULL DEFAULT `'CUSTOMER'` — values: `CUSTOMER`, `ADMIN` |
| `gift_points_balance` | INTEGER | NOT NULL DEFAULT `0` |
| `enabled` | BOOLEAN | NOT NULL DEFAULT `true` |
| `version` | BIGINT | NOT NULL DEFAULT `0` — optimistic lock |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |
| `updated_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `user_addresses`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `user_id` | UUID | FK → `users.id` NOT NULL |
| `address_type` | VARCHAR(20) | NOT NULL — `BILLING`, `CONTACT` |
| `full_name` | VARCHAR(255) | NOT NULL |
| `phone` | VARCHAR(30) | nullable |
| `address_line1` | VARCHAR(255) | NOT NULL |
| `address_line2` | VARCHAR(255) | nullable |
| `city` | VARCHAR(100) | NOT NULL |
| `state_province` | VARCHAR(100) | nullable |
| `postal_code` | VARCHAR(20) | NOT NULL |
| `country` | VARCHAR(100) | NOT NULL |
| `is_default` | BOOLEAN | NOT NULL DEFAULT `false` |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |
| `updated_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `refresh_tokens`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `user_id` | UUID | FK → `users.id` NOT NULL |
| `token_hash` | VARCHAR(64) | UNIQUE NOT NULL — SHA-256 of raw token |
| `expires_at` | TIMESTAMPTZ | NOT NULL |
| `revoked` | BOOLEAN | NOT NULL DEFAULT `false` |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `authors`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `name` | VARCHAR(255) | NOT NULL |
| `bio` | TEXT | nullable |
| `nationality` | VARCHAR(100) | nullable |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `categories`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `name` | VARCHAR(100) | UNIQUE NOT NULL |
| `description` | TEXT | nullable |

---

#### `books`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `title` | VARCHAR(500) | NOT NULL |
| `isbn` | VARCHAR(20) | UNIQUE NOT NULL |
| `description` | TEXT | nullable |
| `price` | NUMERIC(10,2) | NOT NULL CHECK (`price > 0`) |
| `pages` | INTEGER | nullable |
| `language` | VARCHAR(50) | DEFAULT `'English'` |
| `published_date` | DATE | nullable |
| `cover_image_url` | TEXT | nullable |
| `download_file_url` | TEXT | nullable — path/URL to ebook file |
| `average_rating` | NUMERIC(3,2) | NOT NULL DEFAULT `0.00` — denormalized |
| `review_count` | INTEGER | NOT NULL DEFAULT `0` — denormalized |
| `author_id` | UUID | FK → `authors.id` NOT NULL |
| `category_id` | UUID | FK → `categories.id` NOT NULL |
| `active` | BOOLEAN | NOT NULL DEFAULT `true` |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |
| `updated_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `inventory`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `book_id` | UUID | FK → `books.id` UNIQUE NOT NULL |
| `quantity` | INTEGER | NOT NULL CHECK (`quantity >= 0`) |
| `updated_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `carts`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `user_id` | UUID | FK → `users.id` UNIQUE NOT NULL |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |
| `updated_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `cart_items`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `cart_id` | UUID | FK → `carts.id` NOT NULL |
| `book_id` | UUID | FK → `books.id` NOT NULL |
| `quantity` | INTEGER | NOT NULL CHECK (`quantity > 0`) |
| UNIQUE | | `(cart_id, book_id)` |

---

#### `orders`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `user_id` | UUID | FK → `users.id` NOT NULL |
| `status` | VARCHAR(30) | NOT NULL — `PENDING`, `CONFIRMED`, `SHIPPED`, `DELIVERED`, `CANCELLED` |
| `subtotal` | NUMERIC(10,2) | NOT NULL |
| `gift_points_used` | INTEGER | NOT NULL DEFAULT `0` |
| `gift_points_discount` | NUMERIC(10,2) | NOT NULL DEFAULT `0.00` |
| `total_amount` | NUMERIC(10,2) | NOT NULL |
| `payment_method` | VARCHAR(50) | NOT NULL — `CREDIT_CARD`, `DEBIT_CARD`, `GIFT_POINTS`, `MIXED` |
| `payment_status` | VARCHAR(30) | NOT NULL — `PENDING`, `PAID`, `REFUNDED` |
| `payment_reference` | VARCHAR(255) | nullable — mock or gateway transaction ID |
| `billing_address_snapshot` | JSONB | NOT NULL — address captured at order time |
| `cancellation_deadline` | TIMESTAMPTZ | NOT NULL — `ordered_at + 48 hours` |
| `cancelled_at` | TIMESTAMPTZ | nullable |
| `cancellation_reason` | TEXT | nullable |
| `ordered_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |
| `updated_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `order_items`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `order_id` | UUID | FK → `orders.id` NOT NULL |
| `book_id` | UUID | FK → `books.id` NOT NULL |
| `quantity` | INTEGER | NOT NULL |
| `unit_price` | NUMERIC(10,2) | NOT NULL — price snapshot at order time |
| `line_total` | NUMERIC(10,2) | NOT NULL — `unit_price × quantity` |

---

#### `payment_transactions`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `order_id` | UUID | FK → `orders.id` NOT NULL |
| `type` | VARCHAR(20) | NOT NULL — `CHARGE`, `REFUND` |
| `payment_method` | VARCHAR(50) | NOT NULL |
| `amount` | NUMERIC(10,2) | NOT NULL |
| `status` | VARCHAR(30) | NOT NULL — `PENDING`, `SUCCESS`, `FAILED`, `REFUNDED` |
| `gateway_reference` | VARCHAR(255) | nullable |
| `failure_reason` | TEXT | nullable |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `gift_point_transactions`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `user_id` | UUID | FK → `users.id` NOT NULL |
| `order_id` | UUID | FK → `orders.id` nullable |
| `type` | VARCHAR(20) | NOT NULL — `EARNED`, `REDEEMED`, `REFUNDED`, `ADJUSTMENT` |
| `points` | INTEGER | NOT NULL — positive = credit, negative = debit |
| `description` | VARCHAR(255) | nullable |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

#### `reviews`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `user_id` | UUID | FK → `users.id` NOT NULL |
| `book_id` | UUID | FK → `books.id` NOT NULL |
| `rating` | SMALLINT | NOT NULL CHECK (`rating BETWEEN 1 AND 5`) |
| `comment` | TEXT | nullable |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |
| UNIQUE | | `(user_id, book_id)` |

---

#### `ebook_access`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `user_id` | UUID | FK → `users.id` NOT NULL |
| `book_id` | UUID | FK → `books.id` NOT NULL |
| `order_id` | UUID | FK → `orders.id` NOT NULL |
| `download_url` | TEXT | NOT NULL |
| `download_count` | INTEGER | NOT NULL DEFAULT `0` |
| `max_downloads` | INTEGER | NOT NULL DEFAULT `5` |
| `access_expires_at` | TIMESTAMPTZ | nullable — null = lifetime access |
| `granted_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |
| `revoked` | BOOLEAN | NOT NULL DEFAULT `false` |
| `revoked_at` | TIMESTAMPTZ | nullable |

---

#### `ai_recommendation_logs`

| Column | Type | Constraints |
|---|---|---|
| `id` | UUID | PK |
| `user_id` | UUID | FK → `users.id` nullable |
| `query_text` | TEXT | nullable |
| `recommended_book_ids` | UUID[] | PostgreSQL array |
| `model_used` | VARCHAR(100) | nullable |
| `created_at` | TIMESTAMPTZ | NOT NULL DEFAULT `now()` |

---

### 2.3 Entity Count Summary

| # | Table | Purpose |
|---|---|---|
| 1 | `users` | Customer and admin accounts |
| 2 | `user_addresses` | Billing and contact addresses |
| 3 | `refresh_tokens` | Secure token revocation |
| 4 | `authors` | Book author profiles |
| 5 | `categories` | Book genre / category taxonomy |
| 6 | `books` | Book catalog with download URL |
| 7 | `inventory` | Stock quantity per book |
| 8 | `carts` | Active cart per user |
| 9 | `cart_items` | Line items within a cart |
| 10 | `orders` | Placed orders with cancellation fields |
| 11 | `order_items` | Line items within an order (price snapshot) |
| 12 | `payment_transactions` | Payment and refund audit trail |
| 13 | `gift_point_transactions` | Immutable points ledger |
| 14 | `reviews` | Customer ratings and comments |
| 15 | `ebook_access` | Post-purchase download grants |
| 16 | `ai_recommendation_logs` | AI query and result telemetry |

---

## 3. Flyway Migration Sequence

All scripts live in `src/main/resources/db/migration/`.  
Naming convention: `V{n}__{description}.sql`

| Version | File | Schema Objects Created |
|---|---|---|
| V1 | `V1__create_users.sql` | `users` table, index on `email` |
| V2 | `V2__create_user_addresses.sql` | `user_addresses` table, index on `user_id` |
| V3 | `V3__create_refresh_tokens.sql` | `refresh_tokens` table, index on `token_hash` |
| V4 | `V4__create_authors.sql` | `authors` table |
| V5 | `V5__create_categories.sql` | `categories` table |
| V6 | `V6__create_books.sql` | `books` table, indexes on `isbn`, `author_id`, `category_id` |
| V7 | `V7__create_inventory.sql` | `inventory` table, unique index on `book_id` |
| V8 | `V8__create_carts.sql` | `carts` table, `cart_items` table, unique index on `(cart_id, book_id)` |
| V9 | `V9__create_orders.sql` | `orders` table, indexes on `user_id`, `status`, `ordered_at` |
| V10 | `V10__create_order_items.sql` | `order_items` table |
| V11 | `V11__create_payment_transactions.sql` | `payment_transactions` table |
| V12 | `V12__create_gift_point_transactions.sql` | `gift_point_transactions` table, index on `user_id` |
| V13 | `V13__create_reviews.sql` | `reviews` table, unique index on `(user_id, book_id)` |
| V14 | `V14__create_ebook_access.sql` | `ebook_access` table, index on `(user_id, book_id)` |
| V15 | `V15__create_ai_recommendation_logs.sql` | `ai_recommendation_logs` table |
| V16 | `V16__seed_data.sql` | Admin user, sample authors, categories, books with download URLs, inventory |

---

## 4. REST API Endpoints

**Base URL:** `http://localhost:8080`  
**Total endpoints:** 53  
**OpenAPI spec:** `GET /v3/api-docs`  
**Swagger UI:** `GET /swagger-ui.html`

---

### 4.1 Auth — `/api/auth`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 1 | POST | `/api/auth/register` | Public | Register new customer account |
| 2 | POST | `/api/auth/login` | Public | Authenticate; returns access + refresh tokens |
| 3 | POST | `/api/auth/refresh` | Refresh token | Issue new access token |
| 4 | POST | `/api/auth/logout` | Bearer | Revoke refresh token |

---

### 4.2 Users — `/api/users`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 5 | GET | `/api/users/me` | CUSTOMER | Own profile + gift points balance |
| 6 | PUT | `/api/users/me` | CUSTOMER | Update full name or password |
| 7 | GET | `/api/users/me/addresses` | CUSTOMER | List own addresses |
| 8 | POST | `/api/users/me/addresses` | CUSTOMER | Add new address |
| 9 | PUT | `/api/users/me/addresses/{id}` | CUSTOMER | Update an address |
| 10 | DELETE | `/api/users/me/addresses/{id}` | CUSTOMER | Delete an address |
| 11 | PUT | `/api/users/me/addresses/{id}/default` | CUSTOMER | Set address as default billing |

---

### 4.3 Books — `/api/books`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 12 | GET | `/api/books` | Public | Paginated list (filter: category, author, language, price, rating) |
| 13 | GET | `/api/books/{id}` | Public | Book detail with rating summary |
| 14 | GET | `/api/books/search` | Public | Full-text search by title / author / description |
| 15 | GET | `/api/books/{id}/reviews` | Public | Paginated reviews for a book |

---

### 4.4 Authors — `/api/authors`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 16 | GET | `/api/authors` | Public | List all authors |
| 17 | GET | `/api/authors/{id}` | Public | Author detail + their books |

---

### 4.5 Categories — `/api/categories`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 18 | GET | `/api/categories` | Public | List all categories |
| 19 | GET | `/api/categories/{id}/books` | Public | Paginated books within a category |

---

### 4.6 Cart — `/api/cart`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 20 | GET | `/api/cart` | CUSTOMER | View cart with line items and running total |
| 21 | POST | `/api/cart/items` | CUSTOMER | Add book to cart (creates cart if not exists) |
| 22 | PUT | `/api/cart/items/{itemId}` | CUSTOMER | Update item quantity |
| 23 | DELETE | `/api/cart/items/{itemId}` | CUSTOMER | Remove item from cart |
| 24 | DELETE | `/api/cart` | CUSTOMER | Clear entire cart |

---

### 4.7 Orders — `/api/orders`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 25 | POST | `/api/orders` | CUSTOMER | Place order (payment method, gift points, billing address) |
| 26 | GET | `/api/orders` | CUSTOMER | Paginated own order history |
| 27 | GET | `/api/orders/{id}` | CUSTOMER | Order detail with items and payment info |
| 28 | POST | `/api/orders/{id}/cancel` | CUSTOMER | Cancel order (enforces 48h window + status check) |

---

### 4.8 My Library — `/api/my-library`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 29 | GET | `/api/my-library` | CUSTOMER | List all purchased ebooks with access details |
| 30 | GET | `/api/my-library/{bookId}/download` | CUSTOMER | Download ebook (checks access, increments count, checks revocation) |

---

### 4.9 Reviews — `/api/reviews` and `/api/books/{bookId}/reviews`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 31 | POST | `/api/books/{bookId}/reviews` | CUSTOMER | Submit a review (one per book per user) |
| 32 | PUT | `/api/reviews/{id}` | CUSTOMER | Update own review |
| 33 | DELETE | `/api/reviews/{id}` | CUSTOMER | Delete own review |

---

### 4.10 Gift Points — `/api/gift-points`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 34 | GET | `/api/gift-points/balance` | CUSTOMER | Current points balance |
| 35 | GET | `/api/gift-points/transactions` | CUSTOMER | Paginated transaction history |

---

### 4.11 AI — `/api/ai`

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 36 | GET | `/api/ai/recommendations` | CUSTOMER | Personalized recommendations based on order history |
| 37 | GET | `/api/ai/similar/{bookId}` | Public | Books similar to a given book |
| 38 | POST | `/api/ai/search` | Public | Natural-language book search |

---

### 4.12 Admin — `/api/admin`

#### Catalog Management

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 39 | POST | `/api/admin/books` | ADMIN | Create book (with download URL) |
| 40 | PUT | `/api/admin/books/{id}` | ADMIN | Update book details |
| 41 | DELETE | `/api/admin/books/{id}` | ADMIN | Soft-delete book (`active = false`) |
| 42 | PUT | `/api/admin/books/{id}/inventory` | ADMIN | Set stock quantity |
| 43 | POST | `/api/admin/authors` | ADMIN | Create author |
| 44 | PUT | `/api/admin/authors/{id}` | ADMIN | Update author |
| 45 | POST | `/api/admin/categories` | ADMIN | Create category |
| 46 | PUT | `/api/admin/categories/{id}` | ADMIN | Update category |

#### User Management

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 47 | GET | `/api/admin/users` | ADMIN | Paginated list of all users |
| 48 | GET | `/api/admin/users/{id}` | ADMIN | User detail |
| 49 | PUT | `/api/admin/users/{id}/enable` | ADMIN | Enable or disable a user account |

#### Order Management

| # | Method | Path | Auth Required | Description |
|---|---|---|---|---|
| 50 | GET | `/api/admin/orders` | ADMIN | All orders (paginated, filterable by status / user / date) |
| 51 | GET | `/api/admin/orders/{id}` | ADMIN | Order detail |
| 52 | PUT | `/api/admin/orders/{id}/status` | ADMIN | Advance order status |
| 53 | POST | `/api/admin/gift-points/adjust` | ADMIN | Manual gift-point credit or debit for a user |

---

## 5. Authentication and Authorization

### 5.1 Mechanism

- **Stateless JWT** — no server-side session.
- **Access token:** 1-hour lifespan. Signed with HS256 or RS256. Sent as `Authorization: Bearer <token>`.
- **Refresh token:** 7-day lifespan. Stored hashed (SHA-256) in `refresh_tokens` table. Returned in login response body.
- **Token revocation:** Logout writes `revoked = true` to `refresh_tokens`. A scheduled cleanup removes expired rows daily.

### 5.2 Token Lifecycle

```
POST /api/auth/login
  ← 200 { "accessToken": "eyJ...", "refreshToken": "eyJ...", "expiresIn": 3600 }

Each request:
  Authorization: Bearer <accessToken>

Access token expires →
  POST /api/auth/refresh  { "refreshToken": "..." }
  ← 200 { "accessToken": "new eyJ..." }

Logout →
  POST /api/auth/logout  { "refreshToken": "..." }
  ← 204 No Content  (token marked revoked in DB)
```

### 5.3 Role Model

| Role | Access |
|---|---|
| `CUSTOMER` | Own profile, cart, orders, reviews, gift points, AI features, my library |
| `ADMIN` | All CUSTOMER rights + full catalog management + all orders + user management + gift point adjustments |

### 5.4 Public Routes (No Token Required)

```
POST  /api/auth/register
POST  /api/auth/login
GET   /api/books/**
GET   /api/authors/**
GET   /api/categories/**
GET   /api/ai/similar/**
POST  /api/ai/search
GET   /swagger-ui/**
GET   /v3/api-docs/**
```

### 5.5 Password Security

- BCrypt with strength factor 12.
- Passwords are never stored in plaintext or returned in any response.

---

## 6. Business Workflows

### 6.1 Cart → Checkout → Order Placement

```
Customer adds items to cart
  │
  ▼
POST /api/orders { paymentMethod, giftPointsToRedeem, billingAddressId }
  │
  ├─ 1. Load cart items → validate not empty
  ├─ 2. Check inventory → reject with 409 if insufficient stock
  ├─ 3. Validate gift points redemption → reject if balance insufficient
  │      Cap: redemption discount ≤ 50% of subtotal
  │      Rate: 100 points = $1.00
  ├─ 4. Calculate totals:
  │      subtotal        = sum(unit_price × quantity)
  │      points_discount = giftPointsToRedeem / 100
  │      total_amount    = subtotal − points_discount
  ├─ 5. Capture billing address snapshot (JSONB) from user_addresses
  ├─ 6. Persist Order (status = PENDING)
  │      cancellation_deadline = now() + 48h
  ├─ 7. Persist OrderItems (price snapshot)
  ├─ 8. Call MockPaymentService → persist PaymentTransaction (CHARGE, SUCCESS)
  │      orders.payment_status = PAID
  │      orders.payment_reference = "MOCK-TXN-{UUID}"
  ├─ 9. Deduct gift points used → gift_point_transactions (REDEEMED, negative)
  ├─ 10. Earn gift points  → floor(total_amount) points
  │       gift_point_transactions (EARNED, positive)
  │       users.gift_points_balance updated (optimistic lock)
  ├─ 11. Decrement inventory
  ├─ 12. Grant ebook access → ebook_access rows per book
  └─ 13. Clear cart
  ← 201 { orderId, status: PENDING, cancellationDeadline, ... }
```

### 6.2 Order Status Lifecycle

```
   PENDING
      │  admin confirms
      ▼
  CONFIRMED ──────────────────────────────────┐
      │  admin ships                           │ admin cancels
      ▼                                        ▼
   SHIPPED                                CANCELLED
      │  admin marks delivered
      ▼
  DELIVERED
```

Customer cancellation is only possible when status is `PENDING` or `CONFIRMED`  
**and** `now() < cancellation_deadline`.

### 6.3 48-Hour Cancellation Workflow

```
POST /api/orders/{id}/cancel { "reason": "Changed my mind" }

CancellationService checks:
  1. Order.user_id == authenticated user (or requester is ADMIN)
  2. Order.status IN (PENDING, CONFIRMED)
  3. now() < Order.cancellation_deadline      ← 48h enforcement
  4. Order.status NOT IN (SHIPPED, DELIVERED, CANCELLED)

On success (all checks pass):
  ├─ orders.status           = CANCELLED
  ├─ orders.cancelled_at     = now()
  ├─ orders.cancellation_reason = reason
  ├─ orders.payment_status   = REFUNDED
  ├─ Persist PaymentTransaction (REFUND, SUCCESS)
  ├─ Restore inventory (increment stock)
  ├─ Reverse earned points:  gift_point_transactions (ADJUSTMENT, -earned)
  ├─ Refund redeemed points: gift_point_transactions (REFUNDED, +redeemed)
  ├─ Update users.gift_points_balance (net: balance restored to pre-order value)
  └─ Revoke ebook access:    ebook_access.revoked = true, revoked_at = now()

On failure:
  ├─ Status SHIPPED/DELIVERED → 422 Unprocessable Entity
  ├─ Past 48h window          → 422 Unprocessable Entity
  └─ Wrong user               → 403 Forbidden
```

**Scheduler:** A Spring `@Scheduled` task runs hourly to log/report orders where `now() > cancellation_deadline` and status is still `PENDING`. It does not auto-cancel orders — it only enforces that the customer-facing cancellation endpoint rejects the request.

### 6.4 Gift Points Rules

| Event | Rule |
|---|---|
| **Earn** | `floor(total_amount_after_discount)` points per order. 1 point per $1. Applied after payment succeeds. |
| **Redeem** | 100 points = $1.00 discount. Maximum redemption per order = 50% of subtotal. Customer specifies `giftPointsToRedeem` at checkout. |
| **Refund on cancel** | Points redeemed on the cancelled order are fully refunded. Points earned from that order are reversed. Net effect: balance returns exactly to pre-order value. |
| **Admin adjustment** | Manual credit (positive) or debit (negative) with mandatory description. Written as `ADJUSTMENT` transaction. |
| **Ledger** | Every movement writes an immutable `gift_point_transactions` row. `users.gift_points_balance` is kept in sync transactionally with optimistic lock. |

**Example:**
```
Balance before:  500 pts
Subtotal:        $80.00
Points redeemed: 200 pts → $2.00 discount
Total charged:   $78.00
Points earned:   floor($78) = 78 pts
Balance after:   500 − 200 + 78 = 378 pts

If cancelled:
  Refund redeemed: +200 pts
  Reverse earned:  −78  pts
  Balance:         378 + 200 − 78 = 500 pts ✓
```

### 6.5 Payment Workflow (Mock/Stub)

```
PaymentService (interface)
  └── MockPaymentService (@Primary, always active for capstone)
        ├── charge(orderId, amount, method) → "MOCK-TXN-{UUID}", status=SUCCESS
        ├── refund(orderId, amount)         → "MOCK-REF-{UUID}", status=REFUNDED
        └── simulateFailure flag (application.yml toggle for testing)
```

| Payment Method | Stub Behaviour |
|---|---|
| `CREDIT_CARD` | Returns mock reference, `payment_status = PAID` |
| `DEBIT_CARD` | Returns mock reference, `payment_status = PAID` |
| `GIFT_POINTS` | No external call; points deducted, `payment_status = PAID` |
| `MIXED` | Points deducted for partial amount; mock card call for remainder |

No real payment credentials are required. The `PaymentService` interface allows future gateway integration without changing any other code.

### 6.6 Ebook Access and Download

- Access is granted per-book per-order when the order reaches `CONFIRMED` (or immediately if `PAID` on a digital-only flow).
- Each `ebook_access` row has a `download_count` and `max_downloads` (default 5).
- `GET /api/my-library/{bookId}/download` checks:
  1. Access record exists for `(userId, bookId)`.
  2. `revoked = false`.
  3. `download_count < max_downloads`.
  4. `access_expires_at` is null or in the future.
- On pass: increment `download_count`, return download URL.
- On order cancellation: `ebook_access.revoked = true`.

---

## 7. AI Integration

### 7.1 Design

The AI module is built with an interface/implementation pattern so the app works without a live AI API key:

```
AIRecommendationService (interface)
  ├── MockAIRecommendationService   (@Profile("default", "test") — always active for capstone)
  └── WatsonxAIRecommendationService (@Profile("ai-live") — opt-in with API key)
```

### 7.2 Endpoints

| Endpoint | AI Logic |
|---|---|
| `GET /api/ai/recommendations` | Fetch authenticated user's order history → extract purchased categories/authors → query AI or mock for similar books not yet purchased |
| `GET /api/ai/similar/{bookId}` | Load book's category, author, description → query AI or mock for related books |
| `POST /api/ai/search` | Accept natural-language query string → pass to AI or mock → return ranked list of matching books |

### 7.3 Mock Implementation

The `MockAIRecommendationService`:
- Returns a random selection of books from the same category as the seed book.
- For recommendations: returns top-rated books in categories the user has purchased before.
- For search: performs a simple `ILIKE` title/description match as a fallback.
- Logs every call to `ai_recommendation_logs` regardless of which implementation is active.

### 7.4 Live AI Integration (Optional)

To activate IBM watsonx:
1. Set `spring.profiles.active=ai-live` in `application.yml`.
2. Provide `AI_API_KEY` and `AI_API_URL` as environment variables.
3. `WatsonxAIRecommendationService` constructs prompt → calls REST API → parses ranked book IDs from response.

---

## 8. Technology Stack and Project Structure

### 8.1 Technology Stack

| Component | Technology | Version |
|---|---|---|
| Language | Java | 21 (LTS) |
| Framework | Spring Boot | 3.3.x |
| ORM | Spring Data JPA + Hibernate | 6.x |
| Database | PostgreSQL | 16 |
| Migrations | Flyway | 10.x |
| Security | Spring Security 6 + JJWT | 0.12.x |
| API Docs | SpringDoc OpenAPI 3 | 2.x |
| Validation | Jakarta Bean Validation | 3.x |
| Build | Apache Maven | 3.9.x |
| Testing | JUnit 5 + Mockito + Spring Boot Test | — |
| JSON | Jackson | 2.17.x |

### 8.2 Project Folder Structure

```
ai-specialist-ebookstore-capstone/
├── docs/
│   └── PROJECT_DESIGN.md                   ← this document
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/ebookstore/
    │   │   ├── EbookstoreApplication.java
    │   │   │
    │   │   ├── config/
    │   │   │   ├── SecurityConfig.java
    │   │   │   ├── OpenApiConfig.java
    │   │   │   ├── JacksonConfig.java
    │   │   │   └── SchedulerConfig.java
    │   │   │
    │   │   ├── common/
    │   │   │   ├── exception/
    │   │   │   │   ├── GlobalExceptionHandler.java
    │   │   │   │   ├── ResourceNotFoundException.java
    │   │   │   │   ├── BusinessRuleException.java
    │   │   │   │   └── InsufficientStockException.java
    │   │   │   ├── dto/
    │   │   │   │   ├── PagedResponse.java
    │   │   │   │   └── ErrorResponse.java
    │   │   │   └── util/
    │   │   │       └── SecurityUtils.java
    │   │   │
    │   │   ├── auth/
    │   │   │   ├── AuthController.java
    │   │   │   ├── AuthService.java
    │   │   │   ├── JwtService.java
    │   │   │   ├── JwtAuthenticationFilter.java
    │   │   │   ├── RefreshToken.java          ← @Entity
    │   │   │   ├── RefreshTokenRepository.java
    │   │   │   └── dto/
    │   │   │       ├── LoginRequest.java
    │   │   │       ├── RegisterRequest.java
    │   │   │       └── TokenResponse.java
    │   │   │
    │   │   ├── user/
    │   │   │   ├── User.java                  ← @Entity
    │   │   │   ├── UserAddress.java           ← @Entity
    │   │   │   ├── UserRepository.java
    │   │   │   ├── UserAddressRepository.java
    │   │   │   ├── UserService.java
    │   │   │   ├── UserController.java
    │   │   │   └── dto/
    │   │   │       ├── UserProfileResponse.java
    │   │   │       ├── UpdateProfileRequest.java
    │   │   │       ├── AddressRequest.java
    │   │   │       └── AddressResponse.java
    │   │   │
    │   │   ├── catalog/
    │   │   │   ├── book/
    │   │   │   │   ├── Book.java              ← @Entity
    │   │   │   │   ├── BookRepository.java
    │   │   │   │   ├── BookService.java
    │   │   │   │   ├── BookController.java
    │   │   │   │   └── dto/
    │   │   │   ├── author/
    │   │   │   │   ├── Author.java            ← @Entity
    │   │   │   │   ├── AuthorRepository.java
    │   │   │   │   ├── AuthorService.java
    │   │   │   │   ├── AuthorController.java
    │   │   │   │   └── dto/
    │   │   │   └── category/
    │   │   │       ├── Category.java          ← @Entity
    │   │   │       ├── CategoryRepository.java
    │   │   │       ├── CategoryService.java
    │   │   │       ├── CategoryController.java
    │   │   │       └── dto/
    │   │   │
    │   │   ├── inventory/
    │   │   │   ├── Inventory.java             ← @Entity
    │   │   │   ├── InventoryRepository.java
    │   │   │   └── InventoryService.java
    │   │   │
    │   │   ├── cart/
    │   │   │   ├── Cart.java                  ← @Entity
    │   │   │   ├── CartItem.java              ← @Entity
    │   │   │   ├── CartRepository.java
    │   │   │   ├── CartItemRepository.java
    │   │   │   ├── CartService.java
    │   │   │   ├── CartController.java
    │   │   │   └── dto/
    │   │   │
    │   │   ├── order/
    │   │   │   ├── Order.java                 ← @Entity
    │   │   │   ├── OrderItem.java             ← @Entity
    │   │   │   ├── OrderStatus.java           ← enum
    │   │   │   ├── PaymentMethod.java         ← enum
    │   │   │   ├── PaymentStatus.java         ← enum
    │   │   │   ├── OrderRepository.java
    │   │   │   ├── OrderItemRepository.java
    │   │   │   ├── OrderService.java
    │   │   │   ├── CancellationService.java
    │   │   │   ├── OrderController.java
    │   │   │   └── dto/
    │   │   │
    │   │   ├── payment/
    │   │   │   ├── PaymentService.java        ← interface
    │   │   │   ├── MockPaymentService.java    ← @Primary implementation
    │   │   │   ├── PaymentTransaction.java    ← @Entity
    │   │   │   ├── PaymentTransactionRepository.java
    │   │   │   └── dto/
    │   │   │
    │   │   ├── giftpoints/
    │   │   │   ├── GiftPointTransaction.java  ← @Entity
    │   │   │   ├── GiftPointTransactionRepository.java
    │   │   │   ├── GiftPointsService.java
    │   │   │   ├── GiftPointsController.java
    │   │   │   └── dto/
    │   │   │
    │   │   ├── review/
    │   │   │   ├── Review.java                ← @Entity
    │   │   │   ├── ReviewRepository.java
    │   │   │   ├── ReviewService.java
    │   │   │   ├── ReviewController.java
    │   │   │   └── dto/
    │   │   │
    │   │   ├── library/
    │   │   │   ├── EbookAccess.java           ← @Entity
    │   │   │   ├── EbookAccessRepository.java
    │   │   │   ├── EbookAccessService.java
    │   │   │   ├── LibraryController.java
    │   │   │   └── dto/
    │   │   │
    │   │   ├── ai/
    │   │   │   ├── AIRecommendationService.java          ← interface
    │   │   │   ├── MockAIRecommendationService.java      ← default implementation
    │   │   │   ├── WatsonxAIRecommendationService.java   ← optional live impl
    │   │   │   ├── AIRecommendationLog.java              ← @Entity
    │   │   │   ├── AIRecommendationLogRepository.java
    │   │   │   ├── AIController.java
    │   │   │   └── dto/
    │   │   │
    │   │   └── admin/
    │   │       └── AdminController.java
    │   │
    │   └── resources/
    │       ├── application.yml
    │       ├── application-dev.yml
    │       ├── application-prod.yml
    │       └── db/
    │           └── migration/
    │               ├── V1__create_users.sql
    │               ├── V2__create_user_addresses.sql
    │               ├── V3__create_refresh_tokens.sql
    │               ├── V4__create_authors.sql
    │               ├── V5__create_categories.sql
    │               ├── V6__create_books.sql
    │               ├── V7__create_inventory.sql
    │               ├── V8__create_carts.sql
    │               ├── V9__create_orders.sql
    │               ├── V10__create_order_items.sql
    │               ├── V11__create_payment_transactions.sql
    │               ├── V12__create_gift_point_transactions.sql
    │               ├── V13__create_reviews.sql
    │               ├── V14__create_ebook_access.sql
    │               ├── V15__create_ai_recommendation_logs.sql
    │               └── V16__seed_data.sql
    │
    └── test/
        └── java/com/ebookstore/
            ├── auth/
            ├── user/
            ├── catalog/
            ├── cart/
            ├── order/
            ├── giftpoints/
            ├── review/
            └── library/
```

---

## 9. Assumptions and Limitations

| # | Category | Assumption / Limitation |
|---|---|---|
| 1 | **Payment** | No live payment gateway. `MockPaymentService` always returns success. A `simulateFailure=true` flag in `application.yml` can be enabled to test failure paths. |
| 2 | **Email** | No email verification or notification system. Users are active immediately on registration. |
| 3 | **Single author per book** | Each book has exactly one author. A `book_authors` join table can be added for co-authored books but is out of scope for this capstone. |
| 4 | **Gift points earn rate** | 1 point per $1 of `total_amount` after discount. Redemption: 100 points = $1. Maximum redemption: 50% of subtotal per order. These rates are configurable via `application.yml`. |
| 5 | **AI integration** | `MockAIRecommendationService` is active by default. Live IBM watsonx integration is opt-in via `spring.profiles.active=ai-live` and requires `AI_API_KEY` env variable. |
| 6 | **48-hour cancellation** | Cancellation is available only while `status IN (PENDING, CONFIRMED)` **and** `now() < cancellation_deadline`. Once shipped or delivered, the order is locked. Admin can cancel `PENDING` or `CONFIRMED` orders regardless of the 48-hour window. |
| 7 | **Inventory reservation** | Stock is decremented at order placement. There is no hold/reserve for items in a cart. If two users race to place the same last-copy order, the first to commit wins; the second receives a 409 Conflict. |
| 8 | **Digital-only bookstore** | No physical shipping address is required. The `orders` table has no shipping fields. `user_addresses` stores billing and contact addresses only. |
| 9 | **Refresh token storage** | Refresh tokens are returned in the JSON response body. The client is responsible for secure storage. The server stores only the SHA-256 hash and a revoked flag. |
| 10 | **Download limits** | Each `ebook_access` row defaults to `max_downloads = 5`. This is configurable per book or globally. No expiry is set by default (`access_expires_at = null` = lifetime access). |
| 11 | **Soft-delete for books** | Books are never hard-deleted. Setting `active = false` hides them from the catalog but preserves historical order and review records. |
| 12 | **Rating denormalization** | `books.average_rating` and `books.review_count` are updated in the same transaction as review create/update/delete. This avoids expensive aggregation queries on every book listing. |
| 13 | **Admin cancellation** | Admins can cancel `PENDING` or `CONFIRMED` orders via `POST /api/admin/orders/{id}/cancel` without the 48-hour restriction. |
| 14 | **Seed data** | V16 migration inserts one admin user (credentials in `application-dev.yml`), five sample authors, eight categories, and twenty books with mock download URLs and initial inventory. |
