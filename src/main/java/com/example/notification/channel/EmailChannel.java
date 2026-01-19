package com.example.notification.channel;

import com.example.common.constants.AppConstants;
import com.example.order.entity.Order;
import org.springframework.stereotype.Component;

/**
 * Email notification channel implementation.
 * Sends order notifications via email to customers.
 */
@Component
public class EmailChannel implements NotificationChannel {

    private static final String CHANNEL_TYPE = "email";
    private static final String SUBJECT_CREATED = "Order Confirmation - %s";
    private static final String SUBJECT_STATUS_CHANGED = "Order Status Update - %s";
    private static final String SUBJECT_DEFAULT = "Order Notification - %s";

    private static final String MESSAGE_CREATED =
            "Dear Customer,\n\nYour order %s has been successfully created.\nStatus: %s\nTotal: $%.2f\n\nThank you for your order!";
    private static final String MESSAGE_STATUS_CHANGED =
            "Dear Customer,\n\nYour order %s status has been updated to: %s\n\nThank you for your patience!";
    private static final String MESSAGE_DEFAULT = "Order %s notification: %s";

    @Override
    public String getChannelType() {
        return CHANNEL_TYPE;
    }

    /**
     * Checks if the order has a valid email address.
     *
     * @param order the order to check
     * @return true if the order has a valid email
     */
    @Override
    public boolean isApplicable(Order order) {
        return order.getCustomerEmail() != null && !order.getCustomerEmail().isBlank();
    }

    @Override
    public String getRecipient(Order order) {
        return order.getCustomerEmail();
    }

    /**
     * Builds the email notification payload.
     *
     * @param order the order to notify about
     * @param eventType the type of event
     * @return the notification payload
     */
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
            case AppConstants.EventType.CREATED -> String.format(SUBJECT_CREATED, order.getOrderNumber());
            case AppConstants.EventType.STATUS_CHANGED -> String.format(SUBJECT_STATUS_CHANGED, order.getOrderNumber());
            default -> String.format(SUBJECT_DEFAULT, order.getOrderNumber());
        };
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
