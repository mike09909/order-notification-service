# Order Processing & Notification System

A production-grade order processing and notification system built with Spring Boot, demonstrating clean architecture, event-driven design, and comprehensive testing practices.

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
| Security | Spring Security + JWT | jjwt 0.12.5 |
| Persistence | Spring Data JPA + H2 | - |
| Retry | Spring Retry | - |
| Documentation | SpringDoc OpenAPI | 2.3.0 |
| Testing | JUnit 5 + WireMock | 3.3.1 |
| Build | Maven | 3.9.x |
| Java | JDK | 17+ |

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
git clone <repository-url>
cd order-notification-system

# Build and run
mvn spring-boot:run
```

The application starts at `http://localhost:8080`

### Quick Test

```bash
# 1. Login to get JWT token
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "password"}'

# 2. Create an order (replace <token> with the JWT from step 1)
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST001",
    "customerEmail": "test@example.com",
    "customerPhone": "13800138000",
    "totalAmount": 99.99,
    "description": "Test order"
  }'
```

### Available Endpoints

| Endpoint | Description |
|----------|-------------|
| `http://localhost:8080/swagger-ui.html` | Swagger UI |
| `http://localhost:8080/h2-console` | H2 Database Console |
| `http://localhost:8080/api/v1/auth/login` | Authentication |
| `http://localhost:8080/api/v1/orders` | Order Management |

### Default Users

| Username | Password | Role |
|----------|----------|------|
| admin | password | ADMIN |
| user | password | USER |

## API Documentation

### Authentication

```
POST /api/v1/auth/login
```

### Order Operations

```
POST   /api/v1/orders              # Create order
GET    /api/v1/orders/{id}         # Get order by ID
PATCH  /api/v1/orders/{id}/status  # Update order status
GET    /api/v1/orders              # Search orders (with pagination)
```

### Order Status Lifecycle

```
        CREATED
        /     \
       ↓       ↓
 COMPLETED   CANCELLED
```

## Technical Decisions

### 1. Event-Driven Notification System

**Decision**: Use Spring Events with `@TransactionalEventListener` and `@Async`

**Rationale**:
- The requirement explicitly states "Eventing can be used"
- Decouples order processing from notification delivery
- Notifications don't block the main order flow
- `@TransactionalEventListener(phase = AFTER_COMMIT)` ensures events are only processed after successful order persistence

**Trade-off**: Events are in-memory; in production, consider message queues for reliability.

### 2. Strategy Pattern for Multi-Channel Notifications

**Decision**: Implement `NotificationChannel` interface with `EmailChannel` and `SmsChannel` implementations

**Rationale**:
- Open/Closed Principle: Easy to add new channels without modifying existing code
- Each channel handles its own payload format and recipient extraction
- Channels are selected based on configuration and order data availability

### 3. Exponential Backoff Retry

**Decision**: Use Spring Retry with `@Retryable` annotation

**Rationale**:
- Requirement asks to "Explain how retry is implemented"
- Exponential backoff prevents overwhelming external services
- `@Recover` method handles final failure logging
- Configuration-driven: retry parameters in `application.yml`

**Configuration**:
```yaml
notification:
  retry:
    max-attempts: 3
    initial-interval: 1000    # 1 second
    multiplier: 2.0           # doubles each retry
    max-interval: 10000       # max 10 seconds
```

### 4. JPA Specification for Dynamic Queries

**Decision**: Use `JpaSpecificationExecutor` for order search

**Rationale**:
- Requirement asks for "Search orders (pagination or filtering)"
- Specifications allow composable, dynamic queries
- No additional dependencies (QueryDSL) needed
- Type-safe criteria building

### 5. JWT Authentication

**Decision**: Stateless JWT token authentication

**Rationale**:
- Industry standard for REST APIs
- Stateless: no server-side session storage
- Easy to integrate with microservices architecture
- Simplified implementation acceptable per requirements

### 6. URL Path API Versioning

**Decision**: Version APIs via URL path (`/api/v1/...`)

**Rationale**:
- Industry standard (Google, Twitter, Stripe)
- Debug-friendly: works directly in browsers and tools
- Clear contract for API consumers
- Easy routing for load balancers

### 7. Domain-Based Package Structure

**Decision**: Organize code by business domain, not technical layer

**Rationale**:
- Clear module boundaries (order, notification, auth)
- Each module is self-contained
- Easier transition to microservices if needed
- Better code navigation and understanding

## Testing Strategy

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
mvn test

# Run with coverage report
mvn test jacoco:report
```

### Test Coverage

| Module | Test Type | Focus |
|--------|-----------|-------|
| OrderService | Unit | Business logic, status transitions |
| OrderController | Integration | API endpoints, validation |
| AuthController | Integration | Authentication flow |
| Notification | Integration | Event handling, WireMock |

## Production Considerations

The following enhancements are recommended for production deployment:

| Area | Current | Production Recommendation |
|------|---------|---------------------------|
| Database | H2 (in-memory) | PostgreSQL/MySQL with connection pooling |
| Message Queue | Spring Events | RabbitMQ/Kafka for reliable delivery |
| Caching | None | Redis for order caching |
| Rate Limiting | None | Bucket4j or Redis-based limiting |
| Monitoring | Logging only | Micrometer + Prometheus + Grafana |
| Secrets | application.yml | Vault or AWS Secrets Manager |
| Load Balancing | None | Nginx/ALB with health checks |

## Configuration

### Notification Channels

Configure channels in `application.yml`:

```yaml
notification:
  channels:
    email:
      enabled: true
      endpoint: http://external-email-service/api/send
    sms:
      enabled: true
      endpoint: http://external-sms-service/api/send
```

### JWT Configuration

```yaml
jwt:
  secret: your-256-bit-secret-key
  expiration: 3600  # seconds
```

## License

This project is created for interview demonstration purposes.

---

**Author**: Mike
**Date**: 2026-01-16
