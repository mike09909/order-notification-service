package com.example.order.entity;

/**
 * Order status enumeration representing the order lifecycle.
 */
public enum OrderStatus {

    CREATED,
    CANCELLED,
    COMPLETED;

    /**
     * Check if transition to the target status is valid.
     */
    public boolean canTransitionTo(OrderStatus target) {
        if (this == target) {
            return false;
        }

        return switch (this) {
            case CREATED -> target == COMPLETED || target == CANCELLED;
            case COMPLETED, CANCELLED -> false; // Terminal states
        };
    }
}
