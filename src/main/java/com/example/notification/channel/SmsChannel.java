package com.example.notification.channel;

import com.example.order.entity.Order;
import org.springframework.stereotype.Component;

/**
 * SMS notification channel implementation.
 */
@Component
public class SmsChannel implements NotificationChannel {

    @Override
    public String getChannelType() {
        return "sms";
    }

    @Override
    public boolean isApplicable(Order order) {
        return order.getCustomerPhone() != null && !order.getCustomerPhone().isBlank();
    }

    @Override
    public String getRecipient(Order order) {
        return order.getCustomerPhone();
    }

    @Override
    public NotificationPayload buildPayload(Order order, String eventType) {
        String message = buildMessage(order, eventType);

        return new NotificationPayload(
                order.getCustomerPhone(),
                null, // SMS has no subject
                message,
                order.getOrderNumber(),
                eventType
        );
    }

    private String buildMessage(Order order, String eventType) {
        return switch (eventType) {
            case "CREATED" -> String.format(
                    "Order %s created. Status: %s. Total: $%.2f",
                    order.getOrderNumber(),
                    order.getStatus(),
                    order.getTotalAmount()
            );
            case "STATUS_CHANGED" -> String.format(
                    "Order %s status updated to: %s",
                    order.getOrderNumber(),
                    order.getStatus()
            );
            default -> String.format(
                    "Order %s: %s",
                    order.getOrderNumber(),
                    eventType
            );
        };
    }
}
