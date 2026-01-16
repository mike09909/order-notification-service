package com.example.order.service;

import com.example.common.exception.InvalidStatusTransitionException;
import com.example.common.exception.OrderNotFoundException;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.dto.OrderItemRequest;
import com.example.order.dto.OrderResponse;
import com.example.order.dto.OrderSearchCriteria;
import com.example.order.dto.UpdateStatusRequest;
import com.example.order.entity.Order;
import com.example.order.entity.OrderItem;
import com.example.order.entity.OrderStatus;
import com.example.order.event.OrderStatusChangedEvent;
import com.example.order.repository.OrderRepository;
import com.example.order.repository.OrderSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Service for order management operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    private final AtomicLong orderSequence = new AtomicLong(0);

    /**
     * Create a new order.
     */
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .customerId(request.getCustomerId())
                .customerEmail(request.getCustomerEmail())
                .customerPhone(request.getCustomerPhone())
                .description(request.getDescription())
                .status(OrderStatus.CREATED)
                .build();

        // Map request items to entities
        for (OrderItemRequest itemRequest : request.getItems()) {
            OrderItem item = OrderItem.builder()
                    .order(order)
                    .productId(itemRequest.getProductId())
                    .productName(itemRequest.getProductName())
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(itemRequest.getUnitPrice())
                    .build();
            order.getItems().add(item);
        }

        Order savedOrder = orderRepository.save(order);
        log.info("Order created: {} with {} items", savedOrder.getOrderNumber(), savedOrder.getItems().size());

        // Publish event after transaction commits
        eventPublisher.publishEvent(OrderStatusChangedEvent.created(savedOrder));

        return OrderResponse.fromEntity(savedOrder);
    }

    /**
     * Get order by ID.
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        return OrderResponse.fromEntity(order);
    }

    /**
     * Update order status.
     */
    @Transactional
    public OrderResponse updateStatus(Long id, UpdateStatusRequest request) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        OrderStatus currentStatus = order.getStatus();
        OrderStatus newStatus = request.getStatus();

        if (!currentStatus.canTransitionTo(newStatus)) {
            throw new InvalidStatusTransitionException(currentStatus.name(), newStatus.name());
        }

        order.setStatus(newStatus);
        order = orderRepository.save(order);
        log.info("Order {} status changed: {} -> {}", order.getOrderNumber(), currentStatus, newStatus);

        // Publish event after transaction commits
        eventPublisher.publishEvent(OrderStatusChangedEvent.statusChanged(order, currentStatus));

        return OrderResponse.fromEntity(order);
    }

    /**
     * Search orders with pagination and filtering.
     */
    @Transactional(readOnly = true)
    public Page<OrderResponse> searchOrders(OrderSearchCriteria criteria, Pageable pageable) {
        return orderRepository
                .findAll(OrderSpecification.withCriteria(criteria), pageable)
                .map(OrderResponse::fromEntity);
    }

    /**
     * Generate a unique order number.
     */
    private String generateOrderNumber() {
        String datePrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long sequence = orderSequence.incrementAndGet();
        return String.format("ORD-%s-%04d", datePrefix, sequence);
    }
}
