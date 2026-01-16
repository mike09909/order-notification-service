package com.example.notification.channel;

import com.example.order.entity.Order;

/**
 * Interface for notification channels (Strategy Pattern).
 */
public interface NotificationChannel {

    /**
     * Get the channel type identifier.
     */
    String getChannelType();

    /**
     * Check if this channel is applicable for the given order.
     */
    boolean isApplicable(Order order);

    /**
     * Get the recipient for this channel from the order.
     */
    String getRecipient(Order order);

    /**
     * Build the notification payload.
     */
    NotificationPayload buildPayload(Order order, String eventType);

    /**
     * Notification payload for external system.
     */
    record NotificationPayload(
            String recipient,
            String subject,
            String message,
            String orderNumber,
            String eventType
    ) {}
}
