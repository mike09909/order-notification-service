package com.example.order.controller;

import com.example.auth.service.JwtService;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.dto.OrderItemRequest;
import com.example.order.dto.UpdateStatusRequest;
import com.example.order.entity.OrderStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("OrderController Integration Tests")
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    private String token;

    @BeforeEach
    void setUp() {
        token = jwtService.generateToken("testuser");
    }

    /**
     * Helper method to create a default item list.
     */
    private List<OrderItemRequest> createDefaultItems() {
        return List.of(
                OrderItemRequest.builder()
                        .productId("PROD001")
                        .productName("Test Product")
                        .quantity(1)
                        .unitPrice(BigDecimal.valueOf(99.99))
                        .build()
        );
    }

    @Nested
    @DisplayName("POST /api/v1/orders")
    class CreateOrderTests {

        @Test
        @DisplayName("Should create order with valid request")
        void shouldCreateOrderWithValidRequest() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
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

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.orderNumber").exists())
                    .andExpect(jsonPath("$.status").value("CREATED"))
                    .andExpect(jsonPath("$.customerId").value("CUST001"))
                    .andExpect(jsonPath("$.items").isArray())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.totalAmount").value(1059.97));
        }

        @Test
        @DisplayName("Should return 400 when customer ID is missing")
        void shouldReturn400WhenCustomerIdMissing() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerEmail("test@example.com")
                    .items(createDefaultItems())
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Customer ID")));
        }

        @Test
        @DisplayName("Should return 400 when items are missing")
        void shouldReturn400WhenItemsMissing() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .customerEmail("test@example.com")
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("item")));
        }

        @Test
        @DisplayName("Should return 403 without token")
        void shouldReturn403WithoutToken() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(createDefaultItems())
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/orders/{id}")
    class GetOrderTests {

        @Test
        @DisplayName("Should return order with items when found")
        void shouldReturnOrderWhenFound() throws Exception {
            // First create an order
            CreateOrderRequest createRequest = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .customerEmail("test@example.com")
                    .items(createDefaultItems())
                    .build();

            MvcResult createResult = mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();

            Long orderId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                    .get("id").asLong();

            // Then retrieve it
            mockMvc.perform(get("/api/v1/orders/{id}", orderId)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(orderId))
                    .andExpect(jsonPath("$.customerId").value("CUST001"))
                    .andExpect(jsonPath("$.items").isArray())
                    .andExpect(jsonPath("$.items.length()").value(1));
        }

        @Test
        @DisplayName("Should return 404 when order not found")
        void shouldReturn404WhenNotFound() throws Exception {
            mockMvc.perform(get("/api/v1/orders/{id}", 99999)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value(containsString("99999")));
        }
    }

    @Nested
    @DisplayName("PATCH /api/v1/orders/{id}/status")
    class UpdateStatusTests {

        private Long orderId;

        @BeforeEach
        void setUp() throws Exception {
            // Create an order first
            CreateOrderRequest createRequest = CreateOrderRequest.builder()
                    .customerId("CUST002")
                    .customerEmail("test@example.com")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("PROD001")
                                    .productName("Test Product")
                                    .quantity(2)
                                    .unitPrice(BigDecimal.valueOf(99.99))
                                    .build()
                    ))
                    .build();

            MvcResult result = mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest)))
                    .andExpect(status().isCreated())
                    .andReturn();

            orderId = objectMapper.readTree(result.getResponse().getContentAsString())
                    .get("id").asLong();
        }

        @Test
        @DisplayName("Should update status to COMPLETED")
        void shouldUpdateStatusToCompleted() throws Exception {
            UpdateStatusRequest request = new UpdateStatusRequest(OrderStatus.COMPLETED);

            mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("COMPLETED"));
        }

        @Test
        @DisplayName("Should update status to CANCELLED")
        void shouldUpdateStatusToCancelled() throws Exception {
            UpdateStatusRequest request = new UpdateStatusRequest(OrderStatus.CANCELLED);

            mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CANCELLED"));
        }

        @Test
        @DisplayName("Should return 400 for invalid status transition")
        void shouldReturn400ForInvalidTransition() throws Exception {
            // First complete the order
            mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new UpdateStatusRequest(OrderStatus.COMPLETED))))
                    .andExpect(status().isOk());

            // Then try to set it back to CREATED
            mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new UpdateStatusRequest(OrderStatus.CREATED))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Invalid status transition")));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/orders (Search)")
    class SearchOrdersTests {

        @BeforeEach
        void setUp() throws Exception {
            // Create some test orders
            for (int i = 0; i < 3; i++) {
                CreateOrderRequest request = CreateOrderRequest.builder()
                        .customerId("SEARCH_CUST")
                        .customerEmail("search" + i + "@example.com")
                        .items(List.of(
                                OrderItemRequest.builder()
                                        .productId("PROD00" + i)
                                        .productName("Product " + i)
                                        .quantity(1)
                                        .unitPrice(BigDecimal.valueOf(100 + i))
                                        .build()
                        ))
                        .build();

                mockMvc.perform(post("/api/v1/orders")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                        .andExpect(status().isCreated());
            }
        }

        @Test
        @DisplayName("Should return paginated results")
        void shouldReturnPaginatedResults() throws Exception {
            mockMvc.perform(get("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .param("page", "0")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.totalElements").isNumber())
                    .andExpect(jsonPath("$.size").value(10));
        }

        @Test
        @DisplayName("Should filter by status")
        void shouldFilterByStatus() throws Exception {
            mockMvc.perform(get("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .param("status", "CREATED"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[*].status", everyItem(equalTo("CREATED"))));
        }

        @Test
        @DisplayName("Should filter by customer ID")
        void shouldFilterByCustomerId() throws Exception {
            mockMvc.perform(get("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .param("customerId", "SEARCH_CUST"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[*].customerId", everyItem(equalTo("SEARCH_CUST"))));
        }
    }
}
