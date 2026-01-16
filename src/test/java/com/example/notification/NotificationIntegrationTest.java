package com.example.notification;

import com.example.auth.service.JwtService;
import com.example.notification.entity.NotificationLog;
import com.example.notification.entity.NotificationStatus;
import com.example.notification.repository.NotificationLogRepository;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.dto.OrderItemRequest;
import com.example.order.dto.UpdateStatusRequest;
import com.example.order.entity.OrderStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WireMockTest(httpPort = 8081)
@DisplayName("Notification Integration Tests")
class NotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private NotificationLogRepository notificationLogRepository;

    private String token;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("notification.channels.email.endpoint", () -> "http://localhost:8081/api/email");
        registry.add("notification.channels.sms.endpoint", () -> "http://localhost:8081/api/sms");
    }

    @BeforeEach
    void setUp(WireMockRuntimeInfo wmInfo) {
        token = jwtService.generateToken("testuser");
        notificationLogRepository.deleteAll();
        WireMock.reset();
    }

    @Test
    @DisplayName("Should send notifications when order is created")
    void shouldSendNotificationsWhenOrderCreated() throws Exception {
        // Given: Mock external notification services
        stubFor(WireMock.post(urlEqualTo("/api/email"))
                .willReturn(aResponse().withStatus(200)));
        stubFor(WireMock.post(urlEqualTo("/api/sms"))
                .willReturn(aResponse().withStatus(200)));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId("CUST001")
                .customerEmail("test@example.com")
                .customerPhone("13800138000")
                .description("Test order")
                .items(List.of(
                        OrderItemRequest.builder()
                                .productId("PROD001")
                                .productName("Test Product")
                                .quantity(1)
                                .unitPrice(BigDecimal.valueOf(99.99))
                                .build()
                ))
                .build();

        // When: Create order
        MvcResult result = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        Long orderId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();

        // Then: Verify notifications were sent
        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            WireMock.verify(postRequestedFor(urlEqualTo("/api/email")));
            WireMock.verify(postRequestedFor(urlEqualTo("/api/sms")));
        });

        // Verify notification logs
        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            List<NotificationLog> logs = notificationLogRepository.findByOrderId(orderId);
            assertThat(logs).hasSize(2);
            assertThat(logs).allMatch(log -> log.getStatus() == NotificationStatus.SENT);
        });
    }

    @Test
    @DisplayName("Should send notifications when order status changes")
    void shouldSendNotificationsWhenStatusChanges() throws Exception {
        // Given: Mock services and create order
        stubFor(WireMock.post(urlEqualTo("/api/email"))
                .willReturn(aResponse().withStatus(200)));
        stubFor(WireMock.post(urlEqualTo("/api/sms"))
                .willReturn(aResponse().withStatus(200)));

        CreateOrderRequest createRequest = CreateOrderRequest.builder()
                .customerId("CUST002")
                .customerEmail("test2@example.com")
                .customerPhone("13900139000")
                .items(List.of(
                        OrderItemRequest.builder()
                                .productId("PROD002")
                                .productName("Test Product 2")
                                .quantity(2)
                                .unitPrice(BigDecimal.valueOf(99.99))
                                .build()
                ))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Long orderId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id").asLong();

        // Wait for creation notifications
        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            List<NotificationLog> logs = notificationLogRepository.findByOrderId(orderId);
            assertThat(logs).hasSizeGreaterThanOrEqualTo(2);
        });

        WireMock.reset();
        stubFor(WireMock.post(urlEqualTo("/api/email"))
                .willReturn(aResponse().withStatus(200)));
        stubFor(WireMock.post(urlEqualTo("/api/sms"))
                .willReturn(aResponse().withStatus(200)));

        // When: Update status
        UpdateStatusRequest updateRequest = new UpdateStatusRequest(OrderStatus.COMPLETED);
        mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk());

        // Then: Verify status change notifications
        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            WireMock.verify(postRequestedFor(urlEqualTo("/api/email")));
            WireMock.verify(postRequestedFor(urlEqualTo("/api/sms")));
        });
    }

    @Test
    @DisplayName("Should retry and log failure when external service fails")
    void shouldRetryAndLogFailureWhenServiceFails() throws Exception {
        // Given: Mock services to always fail
        stubFor(WireMock.post(urlEqualTo("/api/email"))
                .willReturn(aResponse().withStatus(500).withBody("Internal Server Error")));
        stubFor(WireMock.post(urlEqualTo("/api/sms"))
                .willReturn(aResponse().withStatus(500).withBody("Internal Server Error")));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId("CUST003")
                .customerEmail("test3@example.com")
                .customerPhone("13700137000")
                .items(List.of(
                        OrderItemRequest.builder()
                                .productId("PROD003")
                                .productName("Test Product 3")
                                .quantity(3)
                                .unitPrice(BigDecimal.valueOf(99.99))
                                .build()
                ))
                .build();

        // When: Create order
        MvcResult result = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        Long orderId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();

        // Then: Verify retries happened (3 attempts each)
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            WireMock.verify(3, postRequestedFor(urlEqualTo("/api/email")));
            WireMock.verify(3, postRequestedFor(urlEqualTo("/api/sms")));
        });

        // Verify failure logs
        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            List<NotificationLog> logs = notificationLogRepository.findByOrderId(orderId);
            assertThat(logs).hasSize(2);
            assertThat(logs).allMatch(log -> log.getStatus() == NotificationStatus.FAILED);
            assertThat(logs).allMatch(log -> log.getRetryCount() == 3);
        });
    }

    @Test
    @DisplayName("Should skip notification if email/phone not provided")
    void shouldSkipNotificationIfContactNotProvided() throws Exception {
        // Given: Mock services
        stubFor(WireMock.post(urlEqualTo("/api/email"))
                .willReturn(aResponse().withStatus(200)));
        stubFor(WireMock.post(urlEqualTo("/api/sms"))
                .willReturn(aResponse().withStatus(200)));

        // Create order without email and phone
        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId("CUST004")
                .items(List.of(
                        OrderItemRequest.builder()
                                .productId("PROD004")
                                .productName("Test Product 4")
                                .quantity(1)
                                .unitPrice(BigDecimal.valueOf(99.99))
                                .build()
                ))
                .build();

        // When: Create order
        MvcResult result = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        Long orderId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();

        // Then: Wait and verify no notifications were sent
        Thread.sleep(2000);

        WireMock.verify(0, postRequestedFor(urlEqualTo("/api/email")));
        WireMock.verify(0, postRequestedFor(urlEqualTo("/api/sms")));

        List<NotificationLog> logs = notificationLogRepository.findByOrderId(orderId);
        assertThat(logs).isEmpty();
    }
}
