package com.example.order.service;

import com.example.common.constants.AppConstants;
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
 * Handles order creation, retrieval, status updates, and search functionality.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    private final AtomicLong orderSequence = new AtomicLong(0);

    /**
     * Creates a new order with the specified items.
     *
     * @param request the order creation request containing customer info and items
     * @return the created order response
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
     * Retrieves an order by its ID.
     *
     * @param id the order ID
     * @return the order response
     * @throws OrderNotFoundException if order not found
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        return OrderResponse.fromEntity(order);
    }

    /**
     * Updates the status of an existing order.
     * Validates the status transition before applying.
     *
     * @param id the order ID
     * @param request the status update request
     * @return the updated order response
     * @throws OrderNotFoundException if order not found
     * @throws InvalidStatusTransitionException if status transition is not allowed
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
     * Searches orders with pagination and filtering.
     *
     * @param criteria the search criteria
     * @param pageable the pagination parameters
     * @return a page of matching orders
     */
    @Transactional(readOnly = true)
    public Page<OrderResponse> searchOrders(OrderSearchCriteria criteria, Pageable pageable) {
        return orderRepository
                .findAll(OrderSpecification.withCriteria(criteria), pageable)
                .map(OrderResponse::fromEntity);
    }

    /**
     * Generates a unique order number in format: ORD-YYYYMMDD-XXXX.
     *
     * @return the generated order number
     */
    private String generateOrderNumber() {
        String datePrefix = LocalDate.now().format(DateTimeFormatter.ofPattern(AppConstants.OrderFormat.DATE_FORMAT));
        long sequence = orderSequence.incrementAndGet();
        return String.format(AppConstants.OrderFormat.ORDER_NUMBER_PATTERN, datePrefix, sequence);
    }
}
