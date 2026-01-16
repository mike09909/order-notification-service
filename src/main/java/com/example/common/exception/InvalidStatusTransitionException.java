package com.example.common.exception;

/**
 * Exception thrown when an invalid order status transition is attempted.
 */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(String currentStatus, String targetStatus) {
        super(String.format("Invalid status transition: %s -> %s", currentStatus, targetStatus));
    }
}
