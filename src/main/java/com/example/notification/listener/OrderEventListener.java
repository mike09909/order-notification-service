package com.example.notification.listener;

import com.example.notification.service.NotificationService;
import com.example.order.event.OrderStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Event listener for order status changes.
 * Triggers notification delivery asynchronously after transaction commits.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private final NotificationService notificationService;

    /**
     * Handle order status changed events.
     *
     * - Listens only after the transaction commits successfully
     * - Executes asynchronously to not block the main thread
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderStatusChanged(OrderStatusChangedEvent event) {
        log.info("Received order event: {} for order {}",
                event.getEventType(), event.getOrder().getOrderNumber());

        try {
            notificationService.sendNotifications(event.getOrder(), event.getEventType());
        } catch (Exception e) {
            // Log the error but don't rethrow - we don't want to affect the main flow
            log.error("Error processing notifications for order {}: {}",
                    event.getOrder().getOrderNumber(), e.getMessage(), e);
        }
    }
}
