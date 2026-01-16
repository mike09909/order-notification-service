package com.example.order.service;

import com.example.common.exception.InvalidStatusTransitionException;
import com.example.common.exception.OrderNotFoundException;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.dto.OrderItemRequest;
import com.example.order.dto.OrderResponse;
import com.example.order.dto.UpdateStatusRequest;
import com.example.order.entity.Order;
import com.example.order.entity.OrderItem;
import com.example.order.entity.OrderStatus;
import com.example.order.event.OrderStatusChangedEvent;
import com.example.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService Unit Tests")
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private OrderService orderService;

    @Nested
    @DisplayName("Create Order")
    class CreateOrderTests {

        private CreateOrderRequest request;

        @BeforeEach
        void setUp() {
            request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .customerEmail("test@example.com")
                    .customerPhone("13800138000")
                    .description("Test order")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("PROD001")
                                    .productName("Laptop")
                                    .quantity(1)
                                    .unitPrice(BigDecimal.valueOf(999.99))
                                    .build(),
                            OrderItemRequest.builder()
                                    .productId("PROD002")
                                    .productName("Mouse")
                                    .quantity(2)
                                    .unitPrice(BigDecimal.valueOf(29.99))
                                    .build()
                    ))
                    .build();
        }

        @Test
        @DisplayName("Should create order with CREATED status and items")
        void shouldCreateOrderWithCreatedStatus() {
            // Given
            when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
                Order order = invocation.getArgument(0);
                order.setId(1L);
                return order;
            });

            // When
            OrderResponse response = orderService.createOrder(request);

            // Then
            assertThat(response.getStatus()).isEqualTo(OrderStatus.CREATED);
            assertThat(response.getCustomerId()).isEqualTo("CUST001");
            assertThat(response.getOrderNumber()).startsWith("ORD-");
            assertThat(response.getItems()).hasSize(2);
            assertThat(response.getTotalAmount()).isEqualByComparingTo("1059.97");

            verify(orderRepository).save(any(Order.class));
        }

        @Test
        @DisplayName("Should publish OrderStatusChangedEvent on creation")
        void shouldPublishEventOnCreation() {
            // Given
            when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
                Order order = invocation.getArgument(0);
                order.setId(1L);
                return order;
            });

            // When
            orderService.createOrder(request);

            // Then
            ArgumentCaptor<OrderStatusChangedEvent> eventCaptor =
                    ArgumentCaptor.forClass(OrderStatusChangedEvent.class);
            verify(eventPublisher).publishEvent(eventCaptor.capture());

            OrderStatusChangedEvent event = eventCaptor.getValue();
            assertThat(event.getEventType()).isEqualTo("CREATED");
        }
    }

    @Nested
    @DisplayName("Get Order")
    class GetOrderTests {

        @Test
        @DisplayName("Should return order with items when found")
        void shouldReturnOrderWhenFound() {
            // Given
            Order order = Order.builder()
                    .id(1L)
                    .orderNumber("ORD-001")
                    .customerId("CUST001")
                    .status(OrderStatus.CREATED)
                    .items(new ArrayList<>())
                    .build();
            OrderItem item = OrderItem.builder()
                    .id(1L)
                    .order(order)
                    .productId("PROD001")
                    .productName("Test Product")
                    .quantity(1)
                    .unitPrice(BigDecimal.valueOf(99.99))
                    .build();
            order.getItems().add(item);

            when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

            // When
            OrderResponse response = orderService.getOrderById(1L);

            // Then
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getOrderNumber()).isEqualTo("ORD-001");
            assertThat(response.getItems()).hasSize(1);
            assertThat(response.getTotalAmount()).isEqualByComparingTo("99.99");
        }

        @Test
        @DisplayName("Should throw exception when order not found")
        void shouldThrowExceptionWhenNotFound() {
            // Given
            when(orderRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> orderService.getOrderById(999L))
                    .isInstanceOf(OrderNotFoundException.class)
                    .hasMessageContaining("999");
        }
    }

    @Nested
    @DisplayName("Update Status")
    class UpdateStatusTests {

        private Order existingOrder;

        @BeforeEach
        void setUp() {
            existingOrder = Order.builder()
                    .id(1L)
                    .orderNumber("ORD-001")
                    .customerId("CUST001")
                    .status(OrderStatus.CREATED)
                    .items(new ArrayList<>())
                    .build();
        }

        @Test
        @DisplayName("Should update status from CREATED to COMPLETED")
        void shouldUpdateStatusFromCreatedToCompleted() {
            // Given
            when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));
            when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

            UpdateStatusRequest request = new UpdateStatusRequest(OrderStatus.COMPLETED);

            // When
            OrderResponse response = orderService.updateStatus(1L, request);

            // Then
            assertThat(response.getStatus()).isEqualTo(OrderStatus.COMPLETED);
            verify(eventPublisher).publishEvent(any(OrderStatusChangedEvent.class));
        }

        @Test
        @DisplayName("Should update status from CREATED to CANCELLED")
        void shouldUpdateStatusFromCreatedToCancelled() {
            // Given
            when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));
            when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

            UpdateStatusRequest request = new UpdateStatusRequest(OrderStatus.CANCELLED);

            // When
            OrderResponse response = orderService.updateStatus(1L, request);

            // Then
            assertThat(response.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        }

        @Test
        @DisplayName("Should throw exception for invalid transition COMPLETED to CREATED")
        void shouldThrowExceptionForInvalidTransition() {
            // Given
            existingOrder.setStatus(OrderStatus.COMPLETED);
            when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));

            UpdateStatusRequest request = new UpdateStatusRequest(OrderStatus.CREATED);

            // When/Then
            assertThatThrownBy(() -> orderService.updateStatus(1L, request))
                    .isInstanceOf(InvalidStatusTransitionException.class)
                    .hasMessageContaining("COMPLETED")
                    .hasMessageContaining("CREATED");
        }

        @Test
        @DisplayName("Should throw exception for same status transition")
        void shouldThrowExceptionForSameStatusTransition() {
            // Given
            when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));

            UpdateStatusRequest request = new UpdateStatusRequest(OrderStatus.CREATED);

            // When/Then
            assertThatThrownBy(() -> orderService.updateStatus(1L, request))
                    .isInstanceOf(InvalidStatusTransitionException.class);
        }
    }
}
