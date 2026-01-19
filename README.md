# Order Processing & Notification System

A production-grade order processing and notification system built with Spring Boot, demonstrating clean architecture, event-driven design, and comprehensive testing practices.

---

> **Test Status:** 98 Tests | 100% Passed | 95%+ Core Coverage

---

## Quick Start

```bash
# 1. Build and run
./mvnw spring-boot:run

# 2. Open Swagger UI
open http://localhost:8080/swagger-ui.html

# 3. Login: admin / password
```

---

## Table of Contents

- [Features](#features)
- [Technical Stack](#technical-stack)
- [Architecture](#architecture)
- [Getting Started](#getting-started)
- [API Documentation](#api-documentation)
- [Technical Decisions](#technical-decisions)
- [Testing Strategy](#testing-strategy)
- [Production Considerations](#production-considerations)

## Features

- **Order Management**: Create, retrieve, update, and search orders with pagination
- **Order Lifecycle**: Controlled status transitions (CREATED → COMPLETED/CANCELLED)
- **Multi-channel Notifications**: Email and SMS notifications via configurable channels
- **Event-driven Architecture**: Asynchronous notification processing using Spring Events
- **Retry Mechanism**: Exponential backoff retry for failed notifications
- **JWT Authentication**: Stateless token-based security
- **API Documentation**: Interactive Swagger UI

## Technical Stack

| Category | Technology | Version |
|----------|------------|---------|
| Framework | Spring Boot | 3.2.2 |
| Language | Java | 17+ |
| Security | Spring Security + JWT | jjwt 0.12.5 |
| Persistence | Spring Data JPA + H2 | - |
| Retry | Spring Retry | - |
| Documentation | SpringDoc OpenAPI | 2.3.0 |
| Testing | JUnit 5 + WireMock | 3.3.1 |
| Coverage | JaCoCo | 0.8.11 |
| Build | Maven | 3.9.x |

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                   Spring Security (JWT)                      │
└─────────────────────┬───────────────────────────────────────┘
                      │
┌─────────────────────▼───────────────────────────────────────┐
│                   Order Module                               │
│  Controller → Service → Repository (JPA + Specification)    │
└─────────────────────┬───────────────────────────────────────┘
                      │ Spring Event (Async)
┌─────────────────────▼───────────────────────────────────────┐
│                 Notification Module                          │
│  EventListener → NotificationService → NotificationSender   │
│                 (Strategy Pattern)      (@Retryable)        │
└─────────────────────────────────────────────────────────────┘
```

### Project Structure

```
src/main/java/com/example/
├── OrderNotificationApplication.java
├── order/           # Order management module
├── notification/    # Notification delivery module
├── auth/            # JWT authentication module
└── common/          # Shared configurations and utilities
```

## Getting Started

### Prerequisites

- JDK 17 or higher
- Maven 3.9.x

### Running the Application

```bash
# Clone the repository
git clone git@github.com:mike09909/order-notification-service.git
cd order-notification-service

# Build and run (no Maven installation required)
./mvnw spring-boot:run
```

The application starts at `http://localhost:8080`

### Available Endpoints

| Endpoint | Description |
|----------|-------------|
| http://localhost:8080/swagger-ui.html | **Swagger UI** - Interactive API Documentation |
| http://localhost:8080/h2-console | H2 Database Console (JDBC URL: `jdbc:h2:mem:orderdb`) |
| http://localhost:8080/api/v1/auth/login | Authentication Endpoint |
| http://localhost:8080/api/v1/orders | Order Management API |

### Default Users

| Username | Password | Role |
|----------|----------|------|
| admin | password | ADMIN |
| user | password | USER |

### Quick Test with cURL

```bash
# 1. Login to get JWT token
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "password"}' | jq -r '.token')

# 2. Create an order
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST001",
    "customerEmail": "customer@example.com",
    "customerPhone": "+1234567890",
    "description": "Test order",
    "items": [
      {
        "productId": "PROD001",
        "productName": "Wireless Keyboard",
        "quantity": 2,
        "unitPrice": 49.99
      }
    ]
  }'

# 3. Get order by ID
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/v1/orders/1

# 4. Update order status
curl -X PATCH http://localhost:8080/api/v1/orders/1/status \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"status": "COMPLETED"}'

# 5. Search orders with pagination
curl -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/v1/orders?status=CREATED&page=0&size=10"
```

## API Documentation

### Authentication

```
POST /api/v1/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password"
}

Response:
{
  "token": "eyJhbGciOiJIUzI1NiIs...",
  "tokenType": "Bearer",
  "expiresIn": 3600
}
```

### Order Operations

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/orders` | Create a new order |
| GET | `/api/v1/orders/{id}` | Get order by ID |
| PATCH | `/api/v1/orders/{id}/status` | Update order status |
| GET | `/api/v1/orders` | Search orders (with pagination & filters) |

### Order Status Lifecycle

```
        CREATED
        /     \
       ↓       ↓
 COMPLETED   CANCELLED
```

**Valid Transitions:**
- `CREATED` → `COMPLETED`
- `CREATED` → `CANCELLED`

`COMPLETED` and `CANCELLED` are terminal states. Invalid transitions return `400 Bad Request`.

## Technical Decisions

### 1. Event-Driven Notification System

**Decision**: Use Spring Events with `@TransactionalEventListener` and `@Async`

**Rationale**:
- Decouples order processing from notification delivery
- Notifications don't block the main order flow
- `AFTER_COMMIT` phase ensures events fire only after successful persistence

**Trade-off**: In-memory events; for production, consider message queues.

### 2. Strategy Pattern for Multi-Channel Notifications

**Decision**: `NotificationChannel` interface with `EmailChannel` and `SmsChannel` implementations

**Rationale**:
- Open/Closed Principle: Add new channels without modifying existing code
- Each channel handles its own payload format
- Channel selection based on configuration and data availability

### 3. Exponential Backoff Retry

**Decision**: Spring Retry with `@Retryable` annotation

**Configuration**:
```yaml
notification:
  retry:
    max-attempts: 3
    initial-interval: 1000    # 1 second
    multiplier: 2.0           # doubles each retry
    max-interval: 10000       # max 10 seconds
```

**Retry Timeline**: `t=0` → `t=1s` → `t=3s` → fail

### 4. JPA Specification for Dynamic Queries

**Decision**: `JpaSpecificationExecutor` for order search

**Rationale**:
- Composable, dynamic queries
- Type-safe criteria building
- No additional dependencies (QueryDSL) needed

### 5. JWT Stateless Authentication

**Decision**: JWT tokens with HMAC-SHA256 signing

**Rationale**:
- Industry standard for REST APIs
- No server-side session storage
- Horizontally scalable

### 6. Domain-Based Package Structure

**Decision**: Organize by business domain (`order/`, `notification/`, `auth/`)

**Rationale**:
- Clear module boundaries
- Self-contained modules
- Easier microservices transition

## Testing Strategy

### Test Results

```
Tests run: 98, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### Coverage Summary

| Package | Coverage | Description |
|---------|----------|-------------|
| `order.service` | 97% | Order business logic |
| `order.controller` | 100% | REST API endpoints |
| `auth.service` | 100% | JWT token handling |
| `notification.service` | 95% | Notification orchestration |
| `notification.channel` | 85% | Email/SMS channels |

### Test Pyramid

```
           ┌─────────┐
           │  E2E    │  ← WireMock Integration Tests
          ─┴─────────┴─
         ┌─────────────┐
         │ Integration │  ← MockMvc API Tests
        ─┴─────────────┴─
       ┌─────────────────┐
       │   Unit Tests    │  ← Service Layer Tests
      ─┴─────────────────┴─
```

### Running Tests

```bash
# Run all tests
./mvnw test

# Run with coverage report
./mvnw test jacoco:report

# View coverage report
open target/site/jacoco/index.html
```

## Production Considerations

| Area | Current | Production Recommendation |
|------|---------|---------------------------|
| Database | H2 (in-memory) | PostgreSQL/MySQL + HikariCP |
| Messaging | Spring Events | RabbitMQ/Kafka |
| Caching | None | Redis |
| Rate Limiting | None | Bucket4j |
| Monitoring | Logging | Micrometer + Prometheus + Grafana |
| Secrets | application.yml | HashiCorp Vault |
| Container | None | Docker + Kubernetes |

## Configuration

### Notification Channels

```yaml
notification:
  channels:
    email:
      enabled: true
      endpoint: http://email-service/api/send
    sms:
      enabled: true
      endpoint: http://sms-service/api/send
```

### JWT Settings

```yaml
jwt:
  secret: your-256-bit-secret-key-minimum-32-characters
  expiration: 3600  # 1 hour in seconds
```

## Documentation

| Document | Description |
|----------|-------------|
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | Detailed system design with diagrams |
| [TEST_REPORT.md](docs/TEST_REPORT.md) | Complete test coverage report |

## License

This project is created for interview demonstration purposes.

---

**Author:** Mike
**Date:** 2026-01-17
**Java Version:** 17+
**Spring Boot Version:** 3.2.2
