package com.example.auth;

import com.example.auth.service.JwtService;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.dto.OrderItemRequest;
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
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Security Tests")
class SecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    private CreateOrderRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = CreateOrderRequest.builder()
                .customerId("CUST001")
                .items(List.of(
                        OrderItemRequest.builder()
                                .productId("PROD001")
                                .productName("Test")
                                .quantity(1)
                                .unitPrice(BigDecimal.TEN)
                                .build()
                ))
                .build();
    }

    @Nested
    @DisplayName("Token Validation")
    class TokenValidationTests {

        @Test
        @DisplayName("Should reject request without Authorization header")
        void shouldRejectRequestWithoutAuthHeader() throws Exception {
            mockMvc.perform(post("/api/v1/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should reject request with invalid token format")
        void shouldRejectInvalidTokenFormat() throws Exception {
            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "InvalidToken")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should reject request with Bearer prefix but no token")
        void shouldRejectBearerWithoutToken() throws Exception {
            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer ")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should reject request with malformed JWT")
        void shouldRejectMalformedJwt() throws Exception {
            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer not.a.valid.jwt")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should reject request with tampered token")
        void shouldRejectTamperedToken() throws Exception {
            String validToken = jwtService.generateToken("testuser");
            String tamperedToken = validToken.substring(0, validToken.length() - 10) + "tampered12";

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + tamperedToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should reject request with expired token")
        void shouldRejectExpiredToken() throws Exception {
            // Create a service with negative expiration to generate already-expired token
            JwtService expiredTokenService = new JwtService();
            ReflectionTestUtils.setField(expiredTokenService, "secret",
                    "myTestSecretKeyThatIsLongEnoughForHS256Algorithm123456");
            ReflectionTestUtils.setField(expiredTokenService, "expiration", -1L);

            String expiredToken = expiredTokenService.generateToken("testuser");

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + expiredToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should accept valid token")
        void shouldAcceptValidToken() throws Exception {
            String validToken = jwtService.generateToken("testuser");

            mockMvc.perform(post("/api/v1/orders")
                            .header("Authorization", "Bearer " + validToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isCreated());
        }
    }

    @Nested
    @DisplayName("Public Endpoints")
    class PublicEndpointsTests {

        @Test
        @DisplayName("Should allow access to login without token")
        void shouldAllowLoginWithoutToken() throws Exception {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"test\",\"password\":\"test\"}"))
                    .andExpect(status().isUnauthorized()); // 401 for bad credentials, not 403
        }

        @Test
        @DisplayName("Should allow access to Swagger UI without token")
        void shouldAllowSwaggerWithoutToken() throws Exception {
            mockMvc.perform(get("/swagger-ui/index.html"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Should allow access to API docs without token")
        void shouldAllowApiDocsWithoutToken() throws Exception {
            mockMvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("Protected Endpoints")
    class ProtectedEndpointsTests {

        @Test
        @DisplayName("Should protect POST /api/v1/orders")
        void shouldProtectCreateOrder() throws Exception {
            mockMvc.perform(post("/api/v1/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should protect GET /api/v1/orders/{id}")
        void shouldProtectGetOrder() throws Exception {
            mockMvc.perform(get("/api/v1/orders/1"))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should protect GET /api/v1/orders")
        void shouldProtectSearchOrders() throws Exception {
            mockMvc.perform(get("/api/v1/orders"))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should protect PATCH /api/v1/orders/{id}/status")
        void shouldProtectUpdateStatus() throws Exception {
            mockMvc.perform(patch("/api/v1/orders/1/status")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"COMPLETED\"}"))
                    .andExpect(status().isForbidden());
        }
    }
}
