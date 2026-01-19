package com.example.order.validation;

import com.example.auth.service.JwtService;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.dto.OrderItemRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Order Validation Tests")
class OrderValidationTest {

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

    @Nested
    @DisplayName("Customer ID Validation")
    class CustomerIdValidationTests {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t", "\n"})
        @DisplayName("Should reject blank customer ID")
        void shouldRejectBlankCustomerId(String customerId) throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId(customerId)
                    .items(createValidItems())
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Customer ID")));
        }
    }

    @Nested
    @DisplayName("Email Validation")
    class EmailValidationTests {

        @ParameterizedTest
        @ValueSource(strings = {"invalid", "invalid@", "@example.com", "invalid@.com"})
        @DisplayName("Should reject invalid email format")
        void shouldRejectInvalidEmail(String email) throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .customerEmail(email)
                    .items(createValidItems())
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("email")));
        }

        @Test
        @DisplayName("Should accept valid email")
        void shouldAcceptValidEmail() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .customerEmail("valid@example.com")
                    .items(createValidItems())
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("Should accept null email (optional field)")
        void shouldAcceptNullEmail() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .customerEmail(null)
                    .items(createValidItems())
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());
        }
    }

    @Nested
    @DisplayName("Order Items Validation")
    class OrderItemsValidationTests {

        @Test
        @DisplayName("Should reject empty items list")
        void shouldRejectEmptyItems() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(new ArrayList<>())
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("item")));
        }

        @Test
        @DisplayName("Should reject null items list")
        void shouldRejectNullItems() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(null)
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should reject item with blank product ID")
        void shouldRejectBlankProductId() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("")
                                    .productName("Test")
                                    .quantity(1)
                                    .unitPrice(BigDecimal.valueOf(10))
                                    .build()
                    ))
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Product ID")));
        }

        @Test
        @DisplayName("Should reject item with blank product name")
        void shouldRejectBlankProductName() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("PROD001")
                                    .productName("")
                                    .quantity(1)
                                    .unitPrice(BigDecimal.valueOf(10))
                                    .build()
                    ))
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Product name")));
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, -100})
        @DisplayName("Should reject invalid quantity")
        void shouldRejectInvalidQuantity(int quantity) throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("PROD001")
                                    .productName("Test")
                                    .quantity(quantity)
                                    .unitPrice(BigDecimal.valueOf(10))
                                    .build()
                    ))
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Quantity")));
        }

        @Test
        @DisplayName("Should reject negative unit price")
        void shouldRejectNegativeUnitPrice() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("PROD001")
                                    .productName("Test")
                                    .quantity(1)
                                    .unitPrice(BigDecimal.valueOf(-10))
                                    .build()
                    ))
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("price")));
        }

        @Test
        @DisplayName("Should accept zero unit price (free item)")
        void shouldAcceptZeroUnitPrice() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("PROD001")
                                    .productName("Free Sample")
                                    .quantity(1)
                                    .unitPrice(BigDecimal.ZERO)
                                    .build()
                    ))
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.totalAmount").value(0));
        }
    }

    @Nested
    @DisplayName("Total Amount Calculation")
    class TotalAmountCalculationTests {

        @Test
        @DisplayName("Should calculate total correctly for single item")
        void shouldCalculateTotalForSingleItem() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("PROD001")
                                    .productName("Test")
                                    .quantity(3)
                                    .unitPrice(BigDecimal.valueOf(10.50))
                                    .build()
                    ))
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.totalAmount").value(31.50));
        }

        @Test
        @DisplayName("Should calculate total correctly for multiple items")
        void shouldCalculateTotalForMultipleItems() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("PROD001")
                                    .productName("Item 1")
                                    .quantity(2)
                                    .unitPrice(BigDecimal.valueOf(100.00))
                                    .build(),
                            OrderItemRequest.builder()
                                    .productId("PROD002")
                                    .productName("Item 2")
                                    .quantity(5)
                                    .unitPrice(BigDecimal.valueOf(20.00))
                                    .build(),
                            OrderItemRequest.builder()
                                    .productId("PROD003")
                                    .productName("Item 3")
                                    .quantity(1)
                                    .unitPrice(BigDecimal.valueOf(50.50))
                                    .build()
                    ))
                    .build();

            // Total = (2*100) + (5*20) + (1*50.50) = 200 + 100 + 50.50 = 350.50
            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.totalAmount").value(350.50));
        }

        @Test
        @DisplayName("Should handle decimal precision correctly")
        void shouldHandleDecimalPrecision() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST001")
                    .items(List.of(
                            OrderItemRequest.builder()
                                    .productId("PROD001")
                                    .productName("Test")
                                    .quantity(3)
                                    .unitPrice(BigDecimal.valueOf(9.99))
                                    .build()
                    ))
                    .build();

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.totalAmount").value(29.97));
        }
    }

    private List<OrderItemRequest> createValidItems() {
        return List.of(
                OrderItemRequest.builder()
                        .productId("PROD001")
                        .productName("Test Product")
                        .quantity(1)
                        .unitPrice(BigDecimal.valueOf(99.99))
                        .build()
        );
    }
}
