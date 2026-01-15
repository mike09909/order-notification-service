# Order Processing & Notification System - Design Document

**Date:** 2026-01-16
**Author:** Mike
**Status:** Approved

---

## 1. Overview

A simplified order-processing and notification system built with Spring Boot. The system provides REST APIs for order management and sends notifications to external systems when order status changes.

### 1.1 Goals

- Production-grade implementation demonstrating senior-level engineering practices
- Clean architecture with clear module boundaries
- Comprehensive test coverage
- Well-documented technical decisions

### 1.2 Scope

| In Scope | Out of Scope |
|----------|--------------|
| Order CRUD APIs | Payment processing |
| Order status lifecycle | Inventory management |
| Multi-channel notifications | Real message delivery |
| JWT authentication | OAuth2/SSO integration |
| H2 in-memory database | Production database setup |

---

## 2. Architecture

### 2.1 High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        Client                                │
│              (Postman / Web / curl)                         │
└─────────────────────┬───────────────────────────────────────┘
                      │ HTTP + JWT
┌─────────────────────▼───────────────────────────────────────┐
│                   Spring Security                            │
│              (JWT Filter + Authentication)                   │
└─────────────────────┬───────────────────────────────────────┘
                      │
┌─────────────────────▼───────────────────────────────────────┐
│                   Order Module                               │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │ Controller  │→ │  Service    │→ │    Repository       │  │
│  │ (REST API)  │  │ (Business)  │  │ (JPA + Specification)│  │
│  └─────────────┘  └──────┬──────┘  └─────────────────────┘  │
└──────────────────────────┼──────────────────────────────────┘
                           │ Spring Event
┌──────────────────────────▼──────────────────────────────────┐
│                 Notification Module                          │
│  ┌─────────────┐  ┌─────────────────────────────────────┐   │
│  │EventListener│→ │ NotificationService (Strategy)      │   │
│  │  (@Async)   │  │   ├─ EmailChannel                   │   │
│  └─────────────┘  │   ├─ SmsChannel                     │   │
│                   │   └─ (Configurable via YAML)        │   │
│                   └──────────────┬──────────────────────┘   │
└──────────────────────────────────┼──────────────────────────┘
                                   │ HTTP (with Retry)
┌──────────────────────────────────▼──────────────────────────┐
│              External Systems (WireMock in tests)            │
└─────────────────────────────────────────────────────────────┘
```

### 2.2 Key Design Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Architecture | Domain-based packaging | Clear module boundaries, microservice-ready |
| Notification | Spring Events + @Async | Decoupled, requirement explicitly allows eventing |
| Multi-channel | Strategy pattern | Open for extension, closed for modification |
| Retry | Spring Retry + exponential backoff | Production-grade reliability |
| Search | JPA Specification | Dynamic queries without extra dependencies |
| Security | JWT | Stateless, industry standard for REST APIs |
| Database | H2 in-memory | Zero setup, easy to run, JPA code is DB-agnostic |
| API versioning | URL path (/api/v1/) | Industry standard, debug-friendly |
| Documentation | SpringDoc OpenAPI | Auto-generated, interactive |

---

## 3. Data Model

### 3.1 Entity Relationship

```
┌─────────────┐       ┌──────────────────┐
│   orders    │──1:N──│ notification_logs │
└─────────────┘       └──────────────────┘

┌─────────────┐
│    users    │  (for JWT authentication)
└─────────────┘
```

### 3.2 Table Definitions

#### orders
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| order_number | VARCHAR(32) | UNIQUE, NOT NULL |
| customer_id | VARCHAR(64) | NOT NULL |
| customer_email | VARCHAR(128) | |
| customer_phone | VARCHAR(32) | |
| status | VARCHAR(20) | NOT NULL (CREATED/CANCELLED/COMPLETED) |
| total_amount | DECIMAL(10,2) | |
| description | VARCHAR(500) | |
| created_at | TIMESTAMP | NOT NULL |
| updated_at | TIMESTAMP | NOT NULL |

#### notification_logs
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| order_id | BIGINT | FK → orders.id, NOT NULL |
| channel | VARCHAR(20) | NOT NULL (EMAIL/SMS) |
| recipient | VARCHAR(128) | NOT NULL |
| status | VARCHAR(20) | NOT NULL (PENDING/SENT/FAILED) |
| event_type | VARCHAR(32) | NOT NULL (CREATED/STATUS_CHANGED) |
| retry_count | INT | DEFAULT 0 |
| error_message | VARCHAR(500) | |
| created_at | TIMESTAMP | NOT NULL |
| sent_at | TIMESTAMP | |

#### users
| Column | Type | Constraints |
|--------|------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT |
| username | VARCHAR(64) | UNIQUE, NOT NULL |
| password | VARCHAR(256) | NOT NULL (BCrypt) |
| role | VARCHAR(20) | NOT NULL (ADMIN/USER) |
| created_at | TIMESTAMP | NOT NULL |

### 3.3 Order Status Lifecycle

```
        CREATED
        /     \
       ↓       ↓
 COMPLETED   CANCELLED
```

---

## 4. API Design

### 4.1 Authentication

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/auth/login` | Login and get JWT token |

### 4.2 Order Management

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/orders` | Create a new order |
| GET | `/api/v1/orders/{id}` | Retrieve order details |
| PATCH | `/api/v1/orders/{id}/status` | Update order status |
| GET | `/api/v1/orders` | Search orders (pagination + filtering) |

### 4.3 Request/Response Examples

#### Create Order
```json
// POST /api/v1/orders
// Request
{
  "customerId": "CUST001",
  "customerEmail": "customer@example.com",
  "customerPhone": "13800138000",
  "totalAmount": 299.99,
  "description": "Test order"
}

// Response: 201 Created
{
  "id": 1,
  "orderNumber": "ORD-20260116-0001",
  "status": "CREATED",
  "createdAt": "2026-01-16T12:00:00Z"
}
```

#### Update Status
```json
// PATCH /api/v1/orders/{id}/status
// Request
{ "status": "COMPLETED" }

// Response: 200 OK
{
  "id": 1,
  "orderNumber": "ORD-20260116-0001",
  "status": "COMPLETED",
  "updatedAt": "2026-01-16T12:30:00Z"
}
```

#### Search Orders
```json
// GET /api/v1/orders?status=CREATED&page=0&size=10
// Response: 200 OK
{
  "content": [...],
  "page": 0,
  "size": 10,
  "totalElements": 25,
  "totalPages": 3
}
```

### 4.4 Error Response Format

```json
{
  "timestamp": "2026-01-16T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid status transition: COMPLETED -> CREATED",
  "path": "/api/v1/orders/1/status"
}
```

---

## 5. Notification System

### 5.1 Event-Driven Flow

```
Order Status Changed
        │
        ▼
┌───────────────────────────────┐
│ OrderService                  │
│  - Save order                 │
│  - Save notification log      │
│    (status: PENDING)          │
│  - Publish event              │
│    @TransactionalEventListener│
└───────────────┬───────────────┘
                │ After Commit
                ▼
┌───────────────────────────────┐
│ OrderEventListener (@Async)   │
│  - Receive event              │
│  - Call NotificationService   │
└───────────────┬───────────────┘
                │
                ▼
┌───────────────────────────────┐
│ NotificationService           │
│  - Load enabled channels      │
│  - For each channel:          │
│    - Send via NotificationSender
└───────────────┬───────────────┘
                │
                ▼
┌───────────────────────────────┐
│ NotificationSender (@Retryable)
│  - Call external system       │
│  - Retry on failure           │
│  - Update log status          │
└───────────────────────────────┘
```

### 5.2 Strategy Pattern for Channels

```java
public interface NotificationChannel {
    String getChannelType();
    NotificationRequest buildRequest(Order order, String eventType);
}

// Implementations: EmailChannel, SmsChannel
// Selected based on configuration
```

### 5.3 Configuration

```yaml
notification:
  channels:
    email:
      enabled: true
      endpoint: http://localhost:8081/api/email
    sms:
      enabled: true
      endpoint: http://localhost:8081/api/sms
  retry:
    max-attempts: 3
    initial-interval: 1000
    multiplier: 2.0
    max-interval: 10000
```

### 5.4 Retry Mechanism

```
Attempt 1 ──fail──→ Wait 1s ──→ Attempt 2 ──fail──→ Wait 2s ──→ Attempt 3 ──fail──→ @Recover
    │                              │                              │
  success                        success                        success
    ↓                              ↓                              ↓
 Log: SENT                     Log: SENT                     Log: SENT
                                                                  │
                                                               (if all fail)
                                                                  ↓
                                                            Log: FAILED
```

---

## 6. Security

### 6.1 JWT Authentication Flow

```
┌────────┐      POST /api/v1/auth/login       ┌────────────┐
│ Client │ ─────────────────────────────────→ │ AuthController
│        │ ←───────────────────────────────── │            │
└────────┘      { "token": "eyJ..." }         └────────────┘

┌────────┐      GET /api/v1/orders            ┌────────────┐
│ Client │ ─────────────────────────────────→ │ JwtFilter  │
│        │      Authorization: Bearer eyJ...  │            │
└────────┘                                    └─────┬──────┘
                                                    │ Valid?
                                                    ↓
                                              ┌────────────┐
                                              │ Controller │
                                              └────────────┘
```

### 6.2 Security Configuration

- All `/api/v1/**` endpoints require authentication
- `/api/v1/auth/login` is public
- `/swagger-ui/**` and `/v3/api-docs/**` are public
- BCrypt for password encoding
- JWT expiration: 1 hour

---

## 7. Project Structure

```
order-notification-system/
├── pom.xml
├── README.md
├── src/
│   ├── main/
│   │   ├── java/com/example/
│   │   │   ├── OrderNotificationApplication.java
│   │   │   ├── order/
│   │   │   │   ├── controller/
│   │   │   │   ├── service/
│   │   │   │   ├── repository/
│   │   │   │   ├── entity/
│   │   │   │   ├── dto/
│   │   │   │   └── event/
│   │   │   ├── notification/
│   │   │   │   ├── listener/
│   │   │   │   ├── service/
│   │   │   │   ├── channel/
│   │   │   │   ├── entity/
│   │   │   │   ├── repository/
│   │   │   │   └── config/
│   │   │   ├── auth/
│   │   │   │   ├── controller/
│   │   │   │   ├── service/
│   │   │   │   ├── entity/
│   │   │   │   ├── repository/
│   │   │   │   └── dto/
│   │   │   └── common/
│   │   │       ├── config/
│   │   │       ├── exception/
│   │   │       ├── filter/
│   │   │       └── dto/
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-test.yml
│   │       └── data.sql
│   └── test/
│       └── java/com/example/
│           ├── order/
│           ├── notification/
│           └── auth/
└── docs/
    └── plans/
```

---

## 8. Testing Strategy

### 8.1 Test Pyramid

| Level | Type | Focus | Tools |
|-------|------|-------|-------|
| Unit | Service tests | Business logic | JUnit 5, Mockito |
| Integration | API tests | End-to-end flow | MockMvc, H2 |
| Integration | Notification tests | External calls | WireMock |

### 8.2 Test Coverage Targets

| Module | Test Type | Coverage |
|--------|-----------|----------|
| OrderService | Unit | Create, status transitions, validation |
| OrderController | Integration | API requests, auth, pagination |
| NotificationService | Unit | Channel selection, strategy |
| Notification E2E | Integration | Event trigger, retry, WireMock |
| AuthController | Integration | Login, token generation |
| JwtService | Unit | Token create/validate |

---

## 9. Technology Stack

| Category | Technology | Version |
|----------|------------|---------|
| Framework | Spring Boot | 3.2.x |
| Security | Spring Security + JWT | jjwt 0.12.x |
| Persistence | Spring Data JPA + H2 | - |
| Retry | Spring Retry | - |
| Documentation | SpringDoc OpenAPI | 2.x |
| Testing | JUnit 5 + MockMvc + WireMock | - |
| Build | Maven | 3.9.x |
| Java | JDK | 17+ |

---

## 10. Production Considerations

The following items are documented but not implemented due to time constraints:

| Item | Production Approach |
|------|---------------------|
| Rate limiting | Bucket4j or Redis + Lua for distributed limiting |
| Message queue | Replace Spring Events with RabbitMQ/Kafka for reliability |
| Caching | Redis for order caching |
| Monitoring | Micrometer + Prometheus + Grafana |
| Database | PostgreSQL or MySQL with connection pooling |
| Secrets | Vault or AWS Secrets Manager for JWT secrets |

---

## 11. Conventions

- **Language**: All code, comments, and documentation in English
- **API versioning**: URL path style (`/api/v1/`)
- **Commit messages**: English, conventional commits format
- **Code style**: Follow Spring Boot conventions

---

## Appendix: Requirements Checklist

| Requirement | Status |
|-------------|--------|
| Create order API | ✅ |
| Retrieve order API | ✅ |
| Update status API | ✅ |
| Search orders API (pagination/filtering) | ✅ |
| Order lifecycle (CREATED/CANCELLED/COMPLETED) | ✅ |
| Multi-channel notification (Email, SMS) | ✅ |
| Configuration file for channels | ✅ |
| Eventing | ✅ |
| WireMock for external systems | ✅ |
| Database persistence | ✅ |
| Consistent error handling | ✅ |
| Retry mechanism explained | ✅ |
| Spring Security | ✅ |
| Automated tests | ✅ |
| README documentation | ✅ |
| Swagger documentation | ✅ |
