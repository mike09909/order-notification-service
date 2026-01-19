package com.example.notification.channel;

import com.example.common.constants.AppConstants;
import com.example.order.entity.Order;
import org.springframework.stereotype.Component;

/**
 * SMS notification channel implementation.
 * Sends order notifications via SMS to customers.
 */
@Component
public class SmsChannel implements NotificationChannel {

    private static final String CHANNEL_TYPE = "sms";
    private static final String MESSAGE_CREATED = "Order %s created. Status: %s. Total: $%.2f";
    private static final String MESSAGE_STATUS_CHANGED = "Order %s status updated to: %s";
    private static final String MESSAGE_DEFAULT = "Order %s: %s";

    @Override
    public String getChannelType() {
        return CHANNEL_TYPE;
    }

    /**
     * Checks if the order has a valid phone number.
     *
     * @param order the order to check
     * @return true if the order has a valid phone number
     */
    @Override
    public boolean isApplicable(Order order) {
        return order.getCustomerPhone() != null && !order.getCustomerPhone().isBlank();
    }

    @Override
    public String getRecipient(Order order) {
        return order.getCustomerPhone();
    }

    /**
     * Builds the SMS notification payload.
     *
     * @param order the order to notify about
     * @param eventType the type of event
     * @return the notification payload
     */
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
            case AppConstants.EventType.CREATED -> String.format(
                    MESSAGE_CREATED,
                    order.getOrderNumber(),
                    order.getStatus(),
                    order.getTotalAmount()
            );
            case AppConstants.EventType.STATUS_CHANGED -> String.format(
                    MESSAGE_STATUS_CHANGED,
                    order.getOrderNumber(),
                    order.getStatus()
            );
            default -> String.format(
                    MESSAGE_DEFAULT,
                    order.getOrderNumber(),
                    eventType
            );
        };
    }
}
