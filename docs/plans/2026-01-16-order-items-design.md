# Order Items Enhancement Design

## Overview

Add line items to orders, making the order system more realistic and complete for interview demonstration.

## Design Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Pricing model | Simple (stored on item) | Price snapshot at order time; avoids Product catalog scope creep |
| Total amount | Calculated from items | Single source of truth, no sync issues |
| Validation | Minimal | At least 1 item, quantity > 0, unitPrice >= 0 |
| API design | Nested in request | Atomic operation, simpler client code |

## Entity Design

### OrderItem (New)

```java
@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    private String productId;      // e.g., "PROD001"
    private String productName;    // e.g., "Wireless Mouse"
    private Integer quantity;      // e.g., 2
    private BigDecimal unitPrice;  // e.g., 29.99
}
```

### Order (Modified)

```java
@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
private List<OrderItem> items = new ArrayList<>();

// Calculated total - no stored field
public BigDecimal getTotalAmount() {
    return items.stream()
        .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
}
```

## DTO Design

### OrderItemRequest (New)

```java
public class OrderItemRequest {
    @NotBlank(message = "Product ID is required")
    private String productId;

    @NotBlank(message = "Product name is required")
    private String productName;

    @NotNull @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    @NotNull @DecimalMin(value = "0.0", message = "Unit price cannot be negative")
    private BigDecimal unitPrice;
}
```

### CreateOrderRequest (Modified)

```java
public class CreateOrderRequest {
    @NotBlank(message = "Customer ID is required")
    private String customerId;

    private String customerEmail;
    private String customerPhone;
    private String description;

    @NotEmpty(message = "At least one item is required")
    @Valid
    private List<OrderItemRequest> items;

    // totalAmount removed - calculated from items
}
```

### OrderResponse (Modified)

```java
public class OrderResponse {
    // ... existing fields ...
    private BigDecimal totalAmount;  // Calculated value
    private List<OrderItemResponse> items;
}
```

## API Changes

### Create Order

```
POST /api/v1/orders
```

Request:
```json
{
  "customerId": "CUST001",
  "customerEmail": "customer@example.com",
  "customerPhone": "13800138000",
  "description": "Electronics order",
  "items": [
    {
      "productId": "PROD001",
      "productName": "Laptop",
      "quantity": 1,
      "unitPrice": 999.99
    },
    {
      "productId": "PROD002",
      "productName": "Wireless Mouse",
      "quantity": 2,
      "unitPrice": 29.99
    }
  ]
}
```

Response:
```json
{
  "id": 1,
  "orderNumber": "ORD-20260116-0001",
  "customerId": "CUST001",
  "status": "CREATED",
  "totalAmount": 1059.97,
  "items": [
    {
      "id": 1,
      "productId": "PROD001",
      "productName": "Laptop",
      "quantity": 1,
      "unitPrice": 999.99,
      "subtotal": 999.99
    },
    {
      "id": 2,
      "productId": "PROD002",
      "productName": "Wireless Mouse",
      "quantity": 2,
      "unitPrice": 29.99,
      "subtotal": 59.98
    }
  ],
  "createdAt": "2026-01-16T10:30:00"
}
```

## Implementation Scope

### Files to Create

| File | Description |
|------|-------------|
| `order/entity/OrderItem.java` | New entity |
| `order/dto/OrderItemRequest.java` | Input DTO |
| `order/dto/OrderItemResponse.java` | Output DTO |

### Files to Modify

| File | Changes |
|------|---------|
| `order/entity/Order.java` | Add items, getTotalAmount(), remove totalAmount field |
| `order/dto/CreateOrderRequest.java` | Add items, remove totalAmount |
| `order/dto/OrderResponse.java` | Add items, update fromEntity() |
| `order/service/OrderService.java` | Update createOrder() to handle items |
| Test files | Add/update tests for items |

## Testing Strategy

1. **Unit Tests**: Verify total calculation, item mapping
2. **Integration Tests**: Create order with items via API, verify response
3. **Validation Tests**: Empty items list, invalid quantity/price

## Not In Scope

- Product catalog/inventory management
- Item updates after order creation
- Item-level discounts
- Maximum item limits (beyond basic validation)

---

**Author**: Claude
**Date**: 2026-01-16
**Status**: Approved for implementation
