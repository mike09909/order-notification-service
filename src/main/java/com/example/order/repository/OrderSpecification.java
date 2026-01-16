package com.example.order.repository;

import com.example.order.dto.OrderSearchCriteria;
import com.example.order.entity.Order;
import com.example.order.entity.OrderStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;

/**
 * JPA Specifications for dynamic order queries.
 */
public class OrderSpecification {

    private OrderSpecification() {
    }

    public static Specification<Order> withCriteria(OrderSearchCriteria criteria) {
        return Specification
                .where(hasStatus(criteria.getStatus()))
                .and(hasCustomerId(criteria.getCustomerId()))
                .and(hasOrderNumber(criteria.getOrderNumber()))
                .and(createdAfter(criteria.getCreatedFrom()))
                .and(createdBefore(criteria.getCreatedTo()));
    }

    private static Specification<Order> hasStatus(OrderStatus status) {
        return (root, query, cb) -> {
            if (status == null) {
                return null;
            }
            return cb.equal(root.get("status"), status);
        };
    }

    private static Specification<Order> hasCustomerId(String customerId) {
        return (root, query, cb) -> {
            if (customerId == null || customerId.isBlank()) {
                return null;
            }
            return cb.equal(root.get("customerId"), customerId);
        };
    }

    private static Specification<Order> hasOrderNumber(String orderNumber) {
        return (root, query, cb) -> {
            if (orderNumber == null || orderNumber.isBlank()) {
                return null;
            }
            return cb.like(root.get("orderNumber"), "%" + orderNumber + "%");
        };
    }

    private static Specification<Order> createdAfter(LocalDateTime from) {
        return (root, query, cb) -> {
            if (from == null) {
                return null;
            }
            return cb.greaterThanOrEqualTo(root.get("createdAt"), from);
        };
    }

    private static Specification<Order> createdBefore(LocalDateTime to) {
        return (root, query, cb) -> {
            if (to == null) {
                return null;
            }
            return cb.lessThanOrEqualTo(root.get("createdAt"), to);
        };
    }
}
