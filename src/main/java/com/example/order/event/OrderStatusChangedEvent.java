package com.example.order.event;

import com.example.common.constants.AppConstants;
import com.example.order.entity.Order;
import com.example.order.entity.OrderStatus;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Event published when an order status changes.
 * This event is used for asynchronous notification processing.
 */
@Getter
public class OrderStatusChangedEvent extends ApplicationEvent {

    private final Order order;
    private final OrderStatus previousStatus;
    private final String eventType;

    /**
     * Creates an event for new order creation.
     *
     * @param order the newly created order
     * @return the event instance
     */
    public static OrderStatusChangedEvent created(Order order) {
        return new OrderStatusChangedEvent(order, null, AppConstants.EventType.CREATED);
    }

    /**
     * Creates an event for order status change.
     *
     * @param order the order whose status changed
     * @param previousStatus the status before the change
     * @return the event instance
     */
    public static OrderStatusChangedEvent statusChanged(Order order, OrderStatus previousStatus) {
        return new OrderStatusChangedEvent(order, previousStatus, AppConstants.EventType.STATUS_CHANGED);
    }

    private OrderStatusChangedEvent(Order order, OrderStatus previousStatus, String eventType) {
        super(order);
        this.order = order;
        this.previousStatus = previousStatus;
        this.eventType = eventType;
    }
}
