package com.example.order.event;

import com.example.order.entity.Order;
import com.example.order.entity.OrderStatus;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Event published when an order status changes.
 */
@Getter
public class OrderStatusChangedEvent extends ApplicationEvent {

    private final Order order;
    private final OrderStatus previousStatus;
    private final String eventType;

    /**
     * Create event for new order creation.
     */
    public static OrderStatusChangedEvent created(Order order) {
        return new OrderStatusChangedEvent(order, null, "CREATED");
    }

    /**
     * Create event for status change.
     */
    public static OrderStatusChangedEvent statusChanged(Order order, OrderStatus previousStatus) {
        return new OrderStatusChangedEvent(order, previousStatus, "STATUS_CHANGED");
    }

    private OrderStatusChangedEvent(Order order, OrderStatus previousStatus, String eventType) {
        super(order);
        this.order = order;
        this.previousStatus = previousStatus;
        this.eventType = eventType;
    }
}
