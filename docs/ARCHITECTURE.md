# Order Processing & Notification System - Architecture Design Document

**Version:** 1.0
**Author:** Mike
**Date:** 2026-01-17
**Status:** Final

---

## Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [System Overview](#2-system-overview)
3. [Architecture Design](#3-architecture-design)
4. [Component Design](#4-component-design)
5. [Data Model](#5-data-model)
6. [API Design](#6-api-design)
7. [Security Architecture](#7-security-architecture)
8. [Notification System](#8-notification-system)
9. [Error Handling & Resilience](#9-error-handling--resilience)
10. [Technical Decisions](#10-technical-decisions)
11. [Production Considerations](#11-production-considerations)

---

## 1. Executive Summary

### 1.1 Purpose

This document describes the architecture of an Order Processing & Notification System designed to demonstrate enterprise-level Java development practices, including clean architecture, event-driven design, and comprehensive testing.

### 1.2 Scope

The system provides:
- RESTful API for order lifecycle management
- Multi-channel notification delivery (Email, SMS)
- JWT-based authentication and authorization
- Asynchronous event processing with retry mechanisms

### 1.3 Key Requirements

| Requirement | Solution |
|-------------|----------|
| Order CRUD operations | Spring Data JPA with Specification API |
| Multi-channel notifications | Strategy Pattern with pluggable channels |
| Asynchronous processing | Spring Events with @Async |
| Retry mechanism | Spring Retry with exponential backoff |
| Authentication | Stateless JWT tokens |
| API documentation | OpenAPI 3.0 (Swagger UI) |

---

## 2. System Overview

### 2.1 High-Level Architecture

```mermaid
graph TB
    subgraph "Client Layer"
        WEB[Web Client / Swagger UI]
        API[API Consumer]
    end

    subgraph "Application Layer"
        GW[API Gateway / Security Filter]

        subgraph "Order Module"
            OC[Order Controller]
            OS[Order Service]
            OR[Order Repository]
        end

        subgraph "Notification Module"
            EL[Event Listener]
            NS[Notification Service]
            NC[Notification Channels]
            NR[Notification Repository]
        end

        subgraph "Auth Module"
            AC[Auth Controller]
            AS[Auth Service]
            JWT[JWT Provider]
        end
    end

    subgraph "Data Layer"
        DB[(H2 Database)]
    end

    subgraph "External Services"
        EMAIL[Email Service]
        SMS[SMS Service]
    end

    WEB --> GW
    API --> GW
    GW --> OC
    GW --> AC
    OC --> OS
    OS --> OR
    OR --> DB
    OS -.->|Spring Event| EL
    EL --> NS
    NS --> NC
    NC --> EMAIL
    NC --> SMS
    NS --> NR
    NR --> DB
    AC --> AS
    AS --> JWT
```

### 2.2 Technology Stack

| Layer | Technology | Purpose |
|-------|------------|---------|
| Runtime | Java 17 | LTS version with modern features |
| Framework | Spring Boot 3.2.2 | Rapid application development |
| Security | Spring Security + JWT | Authentication & Authorization |
| Persistence | Spring Data JPA | Data access abstraction |
| Database | H2 (In-memory) | Development & Testing |
| Retry | Spring Retry | Fault tolerance |
| Documentation | SpringDoc OpenAPI 2.3 | API documentation |
| Testing | JUnit 5 + WireMock | Comprehensive testing |
| Build | Maven | Dependency management |

---

## 3. Architecture Design

### 3.1 Layered Architecture

```mermaid
graph TB
    subgraph "Presentation Layer"
        REST[REST Controllers]
        DTO[DTOs / Request-Response]
    end

    subgraph "Business Layer"
        SVC[Services]
        EVT[Event Handlers]
        VAL[Validators]
    end

    subgraph "Persistence Layer"
        REPO[Repositories]
        SPEC[Specifications]
        ENT[Entities]
    end

    subgraph "Infrastructure Layer"
        SEC[Security Config]
        ASYNC[Async Config]
        RETRY[Retry Config]
    end

    REST --> SVC
    DTO --> REST
    SVC --> REPO
    SVC --> EVT
    EVT --> SVC
    REPO --> ENT
    REPO --> SPEC
    SEC --> REST
    ASYNC --> EVT
    RETRY --> SVC
```

### 3.2 Package Structure

```
src/main/java/com/example/
├── OrderNotificationApplication.java    # Application entry point
│
├── order/                               # Order bounded context
│   ├── controller/
│   │   └── OrderController.java         # REST endpoints
│   ├── service/
│   │   └── OrderService.java            # Business logic
│   ├── repository/
│   │   ├── OrderRepository.java         # Data access
│   │   └── OrderSpecification.java      # Dynamic queries
│   ├── entity/
│   │   ├── Order.java                   # Order aggregate root
│   │   ├── OrderItem.java               # Order line items
│   │   └── OrderStatus.java             # Status enumeration
│   ├── dto/
│   │   ├── CreateOrderRequest.java
│   │   ├── UpdateStatusRequest.java
│   │   ├── OrderResponse.java
│   │   └── OrderSearchCriteria.java
│   └── event/
│       └── OrderStatusChangedEvent.java # Domain event
│
├── notification/                        # Notification bounded context
│   ├── listener/
│   │   └── OrderEventListener.java      # Event subscriber
│   ├── service/
│   │   ├── NotificationService.java     # Orchestration
│   │   └── NotificationSender.java      # HTTP client with retry
│   ├── channel/
│   │   ├── NotificationChannel.java     # Strategy interface
│   │   ├── EmailChannel.java            # Email implementation
│   │   └── SmsChannel.java              # SMS implementation
│   ├── entity/
│   │   ├── NotificationLog.java         # Audit entity
│   │   └── NotificationStatus.java
│   ├── repository/
│   │   └── NotificationLogRepository.java
│   └── config/
│       └── NotificationProperties.java  # Configuration
│
├── auth/                                # Authentication context
│   ├── controller/
│   │   └── AuthController.java
│   ├── service/
│   │   └── AuthService.java
│   ├── security/
│   │   ├── JwtTokenProvider.java
│   │   ├── JwtAuthenticationFilter.java
│   │   └── SecurityConfig.java
│   ├── entity/
│   │   └── User.java
│   └── dto/
│       ├── LoginRequest.java
│       └── LoginResponse.java
│
└── common/                              # Shared components
    ├── config/
    │   └── AsyncConfig.java
    ├── constants/
    │   └── AppConstants.java
    └── exception/
        ├── GlobalExceptionHandler.java
        ├── OrderNotFoundException.java
        └── InvalidStatusTransitionException.java
```

### 3.3 Design Patterns Used

| Pattern | Location | Purpose |
|---------|----------|---------|
| **Strategy** | NotificationChannel | Pluggable notification channels |
| **Observer** | Spring Events | Decoupled event handling |
| **Repository** | JPA Repositories | Data access abstraction |
| **Builder** | Lombok @Builder | Object construction |
| **DTO** | Request/Response classes | API contract separation |
| **Specification** | OrderSpecification | Dynamic query composition |

---

## 4. Component Design

### 4.1 Order Module

#### 4.1.1 Order Lifecycle State Machine

```mermaid
stateDiagram-v2
    [*] --> CREATED : Create Order
    CREATED --> COMPLETED : Complete
    CREATED --> CANCELLED : Cancel
    COMPLETED --> [*]
    CANCELLED --> [*]
```

#### 4.1.2 Order Service Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant OC as OrderController
    participant OS as OrderService
    participant OR as OrderRepository
    participant EP as EventPublisher
    participant EL as EventListener

    C->>OC: POST /api/v1/orders
    OC->>OC: Validate Request
    OC->>OS: createOrder(request)
    OS->>OS: Generate Order Number
    OS->>OR: save(order)
    OR-->>OS: savedOrder
    OS->>EP: publishEvent(OrderCreated)
    OS-->>OC: OrderResponse
    OC-->>C: 201 Created

    Note over EP,EL: Async after TX commit
    EP->>EL: OrderStatusChangedEvent
    EL->>EL: Process Notifications
```

### 4.2 Notification Module

#### 4.2.1 Multi-Channel Strategy

```mermaid
classDiagram
    class NotificationChannel {
        <<interface>>
        +getChannelType() String
        +isApplicable(Order) boolean
        +getRecipient(Order) String
        +buildPayload(Order, String) NotificationPayload
    }

    class EmailChannel {
        -CHANNEL_TYPE: String
        +getChannelType() String
        +isApplicable(Order) boolean
        +getRecipient(Order) String
        +buildPayload(Order, String) NotificationPayload
        -buildSubject(Order, String) String
        -buildMessage(Order, String) String
    }

    class SmsChannel {
        -CHANNEL_TYPE: String
        +getChannelType() String
        +isApplicable(Order) boolean
        +getRecipient(Order) String
        +buildPayload(Order, String) NotificationPayload
        -buildMessage(Order, String) String
    }

    class NotificationService {
        -channels: List~NotificationChannel~
        -sender: NotificationSender
        +sendNotifications(Order, String) void
    }

    NotificationChannel <|.. EmailChannel
    NotificationChannel <|.. SmsChannel
    NotificationService --> NotificationChannel : uses
```

#### 4.2.2 Notification Flow

```mermaid
flowchart TD
    A[Order Event Received] --> B{For Each Channel}
    B --> C{Channel Enabled?}
    C -->|No| B
    C -->|Yes| D{Has Recipient?}
    D -->|No| B
    D -->|Yes| E[Build Payload]
    E --> F[Create Pending Log]
    F --> G[Send via HTTP]
    G --> H{Success?}
    H -->|Yes| I[Mark as SENT]
    H -->|No| J{Retry Available?}
    J -->|Yes| K[Exponential Backoff]
    K --> G
    J -->|No| L[Mark as FAILED]
    I --> B
    L --> B
```

---

## 5. Data Model

### 5.1 Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ ORDERS : places
    ORDERS ||--|{ ORDER_ITEMS : contains
    ORDERS ||--o{ NOTIFICATION_LOGS : triggers

    USERS {
        bigint id PK
        varchar username UK
        varchar password
        varchar email
        varchar role
        timestamp created_at
    }

    ORDERS {
        bigint id PK
        varchar order_number UK
        varchar customer_id
        varchar customer_email
        varchar customer_phone
        varchar description
        varchar status
        decimal total_amount
        timestamp created_at
        timestamp updated_at
    }

    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        varchar product_id
        varchar product_name
        int quantity
        decimal unit_price
    }

    NOTIFICATION_LOGS {
        bigint id PK
        bigint order_id FK
        varchar channel
        varchar recipient
        varchar event_type
        varchar status
        int retry_count
        varchar error_message
        timestamp created_at
        timestamp sent_at
    }
```

### 5.2 Table Specifications

#### 5.2.1 Orders Table

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | BIGINT | PK, AUTO_INCREMENT | Primary key |
| order_number | VARCHAR(50) | UNIQUE, NOT NULL | Business identifier |
| customer_id | VARCHAR(100) | NOT NULL | Customer reference |
| customer_email | VARCHAR(255) | | Email for notifications |
| customer_phone | VARCHAR(20) | | Phone for SMS |
| description | VARCHAR(500) | | Order description |
| status | VARCHAR(20) | NOT NULL | Order status enum |
| total_amount | DECIMAL(19,2) | | Calculated total |
| created_at | TIMESTAMP | NOT NULL | Creation time |
| updated_at | TIMESTAMP | | Last modification |

#### 5.2.2 Order Status Values

| Status | Description | Allowed Transitions |
|--------|-------------|---------------------|
| CREATED | Initial state | COMPLETED, CANCELLED |
| COMPLETED | Order completed | (terminal) |
| CANCELLED | Order cancelled | (terminal) |

---

## 6. API Design

### 6.1 RESTful Endpoints

#### 6.1.1 Authentication API

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| POST | `/api/v1/auth/login` | Authenticate user | No |

#### 6.1.2 Order API

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| POST | `/api/v1/orders` | Create new order | Yes |
| GET | `/api/v1/orders/{id}` | Get order by ID | Yes |
| PATCH | `/api/v1/orders/{id}/status` | Update order status | Yes |
| GET | `/api/v1/orders` | Search orders | Yes |

### 6.2 Request/Response Examples

#### 6.2.1 Create Order

**Request:**
```json
POST /api/v1/orders
Authorization: Bearer <token>
Content-Type: application/json

{
  "customerId": "CUST001",
  "customerEmail": "customer@example.com",
  "customerPhone": "+1234567890",
  "description": "Express delivery order",
  "items": [
    {
      "productId": "PROD001",
      "productName": "Wireless Keyboard",
      "quantity": 2,
      "unitPrice": 49.99
    }
  ]
}
```

**Response:**
```json
HTTP/1.1 201 Created
Content-Type: application/json

{
  "id": 1,
  "orderNumber": "ORD-20260117-0001",
  "customerId": "CUST001",
  "customerEmail": "customer@example.com",
  "status": "CREATED",
  "totalAmount": 99.98,
  "items": [...],
  "createdAt": "2026-01-17T10:30:00"
}
```

### 6.3 Error Response Format

```json
{
  "timestamp": "2026-01-17T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/orders",
  "details": [
    "customerId: must not be blank",
    "items: must have at least one item"
  ]
}
```

---

## 7. Security Architecture

### 7.1 Authentication Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant F as JWT Filter
    participant AC as AuthController
    participant AS as AuthService
    participant JWT as JwtTokenProvider
    participant DB as Database

    Note over C,DB: Login Flow
    C->>AC: POST /auth/login {username, password}
    AC->>AS: authenticate(username, password)
    AS->>DB: findByUsername(username)
    DB-->>AS: User
    AS->>AS: Verify Password (BCrypt)
    AS->>JWT: generateToken(user)
    JWT-->>AS: JWT Token
    AS-->>AC: LoginResponse
    AC-->>C: {token, type, expiresIn}

    Note over C,DB: Authenticated Request
    C->>F: GET /orders (Authorization: Bearer token)
    F->>JWT: validateToken(token)
    JWT-->>F: Valid + Claims
    F->>F: Set SecurityContext
    F->>AC: Forward Request
    AC-->>C: Response
```

### 7.2 JWT Token Structure

```
Header: {
  "alg": "HS256",
  "typ": "JWT"
}

Payload: {
  "sub": "admin",
  "iat": 1705484400,
  "exp": 1705488000,
  "roles": ["ROLE_ADMIN"]
}

Signature: HMACSHA256(
  base64UrlEncode(header) + "." + base64UrlEncode(payload),
  secret
)
```

### 7.3 Security Configuration

| Endpoint Pattern | Access |
|------------------|--------|
| `/api/v1/auth/**` | Permit All |
| `/swagger-ui/**` | Permit All |
| `/v3/api-docs/**` | Permit All |
| `/h2-console/**` | Permit All |
| `/api/v1/**` | Authenticated |

---

## 8. Notification System

### 8.1 Event-Driven Architecture

```mermaid
flowchart LR
    subgraph "Order Module"
        OS[OrderService]
        EP[EventPublisher]
    end

    subgraph "Spring Event Bus"
        EB((Event Bus))
    end

    subgraph "Notification Module"
        EL[EventListener<br/>@Async]
        NS[NotificationService]
        SENDER[NotificationSender<br/>@Retryable]
    end

    subgraph "External"
        EMAIL[Email API]
        SMS[SMS API]
    end

    OS -->|publish| EP
    EP -->|after commit| EB
    EB -->|async| EL
    EL --> NS
    NS --> SENDER
    SENDER -->|HTTP POST| EMAIL
    SENDER -->|HTTP POST| SMS
```

### 8.2 Retry Configuration

```yaml
notification:
  retry:
    max-attempts: 3
    initial-interval: 1000    # 1 second
    multiplier: 2.0           # exponential backoff
    max-interval: 10000       # 10 seconds max
```

**Retry Timeline:**
```
Attempt 1: Immediate
Attempt 2: After 1 second
Attempt 3: After 2 seconds (1s × 2.0)
Failure:   Log and mark as FAILED
```

### 8.3 Notification Payload

```mermaid
classDiagram
    class NotificationPayload {
        +String recipient
        +String subject
        +String message
        +String orderNumber
        +String eventType
    }
```

---

## 9. Error Handling & Resilience

### 9.1 Exception Hierarchy

```mermaid
classDiagram
    class RuntimeException {
        <<Java>>
    }

    class OrderNotFoundException {
        -Long orderId
        +OrderNotFoundException(Long)
    }

    class InvalidStatusTransitionException {
        -String fromStatus
        -String toStatus
        +InvalidStatusTransitionException(String, String)
    }

    RuntimeException <|-- OrderNotFoundException
    RuntimeException <|-- InvalidStatusTransitionException
```

### 9.2 Global Exception Handler

| Exception | HTTP Status | Response |
|-----------|-------------|----------|
| OrderNotFoundException | 404 | Order not found message |
| InvalidStatusTransitionException | 400 | Invalid transition details |
| MethodArgumentNotValidException | 400 | Validation errors list |
| AuthenticationException | 401 | Authentication required |
| AccessDeniedException | 403 | Access denied |
| Exception | 500 | Internal server error |

### 9.3 Circuit Breaker Pattern (Future Enhancement)

```mermaid
stateDiagram-v2
    [*] --> Closed
    Closed --> Open : Failure threshold reached
    Open --> HalfOpen : Timeout elapsed
    HalfOpen --> Closed : Probe succeeds
    HalfOpen --> Open : Probe fails
```

---

## 10. Technical Decisions

### 10.1 Decision Record: Event-Driven Notifications

| Aspect | Decision |
|--------|----------|
| **Context** | Need to send notifications without blocking order processing |
| **Decision** | Use Spring Events with @TransactionalEventListener and @Async |
| **Rationale** | Decouples modules, ensures DB commit before notification |
| **Trade-off** | In-memory events; consider message queue for production |

### 10.2 Decision Record: Strategy Pattern for Channels

| Aspect | Decision |
|--------|----------|
| **Context** | Support multiple notification channels with different formats |
| **Decision** | Implement NotificationChannel interface with channel-specific implementations |
| **Rationale** | Open/Closed Principle - easy to add new channels |
| **Trade-off** | More classes, but cleaner separation |

### 10.3 Decision Record: JPA Specification for Search

| Aspect | Decision |
|--------|----------|
| **Context** | Need dynamic filtering for order search |
| **Decision** | Use Spring Data JPA Specification API |
| **Rationale** | Type-safe, composable queries without QueryDSL dependency |
| **Trade-off** | Verbose criteria building, but no additional dependencies |

---

## 11. Production Considerations

### 11.1 Scalability Improvements

```mermaid
graph TB
    subgraph "Current (Monolith)"
        APP[Application]
        H2[(H2 In-Memory)]
    end

    subgraph "Production (Distributed)"
        LB[Load Balancer]
        APP1[App Instance 1]
        APP2[App Instance 2]
        APP3[App Instance 3]
        MQ[Message Queue<br/>RabbitMQ/Kafka]
        CACHE[Redis Cache]
        PG[(PostgreSQL)]
    end

    LB --> APP1
    LB --> APP2
    LB --> APP3
    APP1 --> MQ
    APP2 --> MQ
    APP3 --> MQ
    APP1 --> CACHE
    APP2 --> CACHE
    APP3 --> CACHE
    CACHE --> PG
```

### 11.2 Production Checklist

| Area | Current | Production Recommendation |
|------|---------|---------------------------|
| **Database** | H2 (in-memory) | PostgreSQL with connection pooling (HikariCP) |
| **Messaging** | Spring Events | RabbitMQ or Apache Kafka |
| **Caching** | None | Redis for order caching |
| **Rate Limiting** | None | Bucket4j or API Gateway |
| **Monitoring** | Logging | Micrometer + Prometheus + Grafana |
| **Tracing** | None | Zipkin or Jaeger |
| **Secrets** | application.yml | HashiCorp Vault or AWS Secrets Manager |
| **Container** | None | Docker + Kubernetes |
| **CI/CD** | None | GitHub Actions / Jenkins |

### 11.3 Performance Optimization

1. **Database Indexing**
   - Index on `order_number` (already unique)
   - Index on `customer_id` for lookup
   - Index on `status` + `created_at` for search

2. **Connection Pooling**
   ```yaml
   spring:
     datasource:
       hikari:
         maximum-pool-size: 20
         minimum-idle: 5
   ```

3. **Async Thread Pool Tuning**
   ```yaml
   async:
     core-pool-size: 10
     max-pool-size: 50
     queue-capacity: 100
   ```

---

## Appendix A: Glossary

| Term | Definition |
|------|------------|
| **Aggregate Root** | DDD pattern - Order is the aggregate root for OrderItems |
| **Bounded Context** | DDD pattern - Order, Notification, Auth are separate contexts |
| **DTO** | Data Transfer Object for API request/response |
| **JWT** | JSON Web Token for stateless authentication |
| **Specification** | Spring Data pattern for dynamic queries |

---

## Appendix B: References

- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [Spring Security Reference](https://docs.spring.io/spring-security/reference/)
- [Spring Retry](https://github.com/spring-projects/spring-retry)
- [OpenAPI Specification](https://swagger.io/specification/)
- [Domain-Driven Design](https://martinfowler.com/bliki/DomainDrivenDesign.html)

---

*Document generated for Senior Java Engineer Interview Assessment*
