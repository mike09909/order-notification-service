package com.example.notification.channel;

import com.example.order.entity.Order;
import org.springframework.stereotype.Component;

/**
 * Email notification channel implementation.
 */
@Component
public class EmailChannel implements NotificationChannel {

    @Override
    public String getChannelType() {
        return "email";
    }

    @Override
    public boolean isApplicable(Order order) {
        return order.getCustomerEmail() != null && !order.getCustomerEmail().isBlank();
    }

    @Override
    public String getRecipient(Order order) {
        return order.getCustomerEmail();
    }

    @Override
    public NotificationPayload buildPayload(Order order, String eventType) {
        String subject = buildSubject(order, eventType);
        String message = buildMessage(order, eventType);

        return new NotificationPayload(
                order.getCustomerEmail(),
                subject,
                message,
                order.getOrderNumber(),
                eventType
        );
    }

    private String buildSubject(Order order, String eventType) {
        return switch (eventType) {
            case "CREATED" -> "Order Confirmation - " + order.getOrderNumber();
            case "STATUS_CHANGED" -> "Order Status Update - " + order.getOrderNumber();
            default -> "Order Notification - " + order.getOrderNumber();
        };
    }

    private String buildMessage(Order order, String eventType) {
        return switch (eventType) {
            case "CREATED" -> String.format(
                    "Dear Customer,\n\nYour order %s has been successfully created.\nStatus: %s\nTotal: $%.2f\n\nThank you for your order!",
                    order.getOrderNumber(),
                    order.getStatus(),
                    order.getTotalAmount()
            );
            case "STATUS_CHANGED" -> String.format(
                    "Dear Customer,\n\nYour order %s status has been updated to: %s\n\nThank you for your patience!",
                    order.getOrderNumber(),
                    order.getStatus()
            );
            default -> String.format(
                    "Order %s notification: %s",
                    order.getOrderNumber(),
                    eventType
            );
        };
    }
}
