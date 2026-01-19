package com.example.notification.service;

import com.example.notification.channel.NotificationChannel;
import com.example.notification.channel.NotificationChannel.NotificationPayload;
import com.example.notification.config.NotificationProperties;
import com.example.notification.config.NotificationProperties.ChannelConfig;
import com.example.notification.entity.NotificationLog;
import com.example.notification.entity.NotificationStatus;
import com.example.notification.repository.NotificationLogRepository;
import com.example.order.entity.Order;
import com.example.order.entity.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("NotificationService Unit Tests")
class NotificationServiceTest {

    @Mock
    private NotificationSender notificationSender;

    @Mock
    private NotificationLogRepository notificationLogRepository;

    @Mock
    private NotificationProperties properties;

    @Mock
    private NotificationChannel emailChannel;

    @Mock
    private NotificationChannel smsChannel;

    private NotificationService notificationService;

    private Order testOrder;

    @BeforeEach
    void setUp() {
        List<NotificationChannel> channels = List.of(emailChannel, smsChannel);
        notificationService = new NotificationService(channels, notificationSender, notificationLogRepository, properties);

        testOrder = Order.builder()
                .id(1L)
                .orderNumber("ORD-001")
                .customerId("CUST001")
                .customerEmail("test@example.com")
                .customerPhone("13800138000")
                .status(OrderStatus.CREATED)
                .items(new ArrayList<>())
                .build();

        // Setup default channel configs
        Map<String, ChannelConfig> channelConfigs = new HashMap<>();
        ChannelConfig emailConfig = new ChannelConfig();
        emailConfig.setEnabled(true);
        emailConfig.setEndpoint("http://localhost/email");
        channelConfigs.put("email", emailConfig);

        ChannelConfig smsConfig = new ChannelConfig();
        smsConfig.setEnabled(true);
        smsConfig.setEndpoint("http://localhost/sms");
        channelConfigs.put("sms", smsConfig);

        when(properties.getChannels()).thenReturn(channelConfigs);

        NotificationProperties.RetryConfig retryConfig = new NotificationProperties.RetryConfig();
        retryConfig.setMaxAttempts(3);
        when(properties.getRetry()).thenReturn(retryConfig);
    }

    @Nested
    @DisplayName("Send Notifications")
    class SendNotificationsTests {

        @Test
        @DisplayName("Should send notifications via all applicable channels")
        void shouldSendViaAllApplicableChannels() {
            // Given
            when(emailChannel.getChannelType()).thenReturn("email");
            when(emailChannel.isApplicable(testOrder)).thenReturn(true);
            when(emailChannel.getRecipient(testOrder)).thenReturn("test@example.com");
            when(emailChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("test@example.com", "Subject", "Body", "ORD-001", "CREATED"));

            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(true);
            when(smsChannel.getRecipient(testOrder)).thenReturn("13800138000");
            when(smsChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("13800138000", "Subject", "Body", "ORD-001", "CREATED"));

            when(notificationLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // When
            notificationService.sendNotifications(testOrder, "CREATED");

            // Then
            verify(notificationSender).send(eq("email"), any(NotificationPayload.class));
            verify(notificationSender).send(eq("sms"), any(NotificationPayload.class));
        }

        @Test
        @DisplayName("Should skip disabled channels")
        void shouldSkipDisabledChannels() {
            // Given - Override channel configs
            Map<String, ChannelConfig> channelConfigs = new HashMap<>();
            ChannelConfig emailConfig = new ChannelConfig();
            emailConfig.setEnabled(false); // Disabled
            channelConfigs.put("email", emailConfig);

            ChannelConfig smsConfig = new ChannelConfig();
            smsConfig.setEnabled(true);
            smsConfig.setEndpoint("http://localhost/sms");
            channelConfigs.put("sms", smsConfig);

            when(properties.getChannels()).thenReturn(channelConfigs);

            when(emailChannel.getChannelType()).thenReturn("email");
            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(true);
            when(smsChannel.getRecipient(testOrder)).thenReturn("13800138000");
            when(smsChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("13800138000", "Subject", "Body", "ORD-001", "CREATED"));
            when(notificationLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // When
            notificationService.sendNotifications(testOrder, "CREATED");

            // Then
            verify(notificationSender, never()).send(eq("email"), any());
            verify(notificationSender).send(eq("sms"), any());
        }

        @Test
        @DisplayName("Should skip non-applicable channels")
        void shouldSkipNonApplicableChannels() {
            // Given
            when(emailChannel.getChannelType()).thenReturn("email");
            when(emailChannel.isApplicable(testOrder)).thenReturn(false); // Not applicable

            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(true);
            when(smsChannel.getRecipient(testOrder)).thenReturn("13800138000");
            when(smsChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("13800138000", "Subject", "Body", "ORD-001", "CREATED"));
            when(notificationLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // When
            notificationService.sendNotifications(testOrder, "CREATED");

            // Then
            verify(notificationSender, never()).send(eq("email"), any());
            verify(notificationSender).send(eq("sms"), any());
        }

        @Test
        @DisplayName("Should skip channels without config")
        void shouldSkipChannelsWithoutConfig() {
            // Given - No config for email channel
            Map<String, ChannelConfig> channelConfigs = new HashMap<>();
            ChannelConfig smsConfig = new ChannelConfig();
            smsConfig.setEnabled(true);
            smsConfig.setEndpoint("http://localhost/sms");
            channelConfigs.put("sms", smsConfig);

            when(properties.getChannels()).thenReturn(channelConfigs);

            when(emailChannel.getChannelType()).thenReturn("email");
            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(true);
            when(smsChannel.getRecipient(testOrder)).thenReturn("13800138000");
            when(smsChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("13800138000", "Subject", "Body", "ORD-001", "CREATED"));
            when(notificationLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // When
            notificationService.sendNotifications(testOrder, "CREATED");

            // Then
            verify(notificationSender, never()).send(eq("email"), any());
            verify(notificationSender).send(eq("sms"), any());
        }
    }

    @Nested
    @DisplayName("Notification Logging")
    class NotificationLoggingTests {

        @Test
        @DisplayName("Should create log entry with PENDING status initially")
        void shouldCreatePendingLogInitially() {
            // Given
            when(emailChannel.getChannelType()).thenReturn("email");
            when(emailChannel.isApplicable(testOrder)).thenReturn(true);
            when(emailChannel.getRecipient(testOrder)).thenReturn("test@example.com");
            when(emailChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("test@example.com", "Subject", "Body", "ORD-001", "CREATED"));

            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(false);

            // Capture the status at the first save
            AtomicReference<NotificationStatus> firstSaveStatus = new AtomicReference<>();
            when(notificationLogRepository.save(any())).thenAnswer(inv -> {
                NotificationLog log = inv.getArgument(0);
                if (firstSaveStatus.get() == null) {
                    firstSaveStatus.set(log.getStatus());
                }
                return log;
            });

            // When
            notificationService.sendNotifications(testOrder, "CREATED");

            // Then - First save should have been with PENDING status
            assertThat(firstSaveStatus.get()).isEqualTo(NotificationStatus.PENDING);
        }

        @Test
        @DisplayName("Should update log to SENT on success")
        void shouldUpdateLogToSentOnSuccess() {
            // Given
            when(emailChannel.getChannelType()).thenReturn("email");
            when(emailChannel.isApplicable(testOrder)).thenReturn(true);
            when(emailChannel.getRecipient(testOrder)).thenReturn("test@example.com");
            when(emailChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("test@example.com", "Subject", "Body", "ORD-001", "CREATED"));

            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(false);

            // Track the final status
            AtomicReference<NotificationStatus> finalStatus = new AtomicReference<>();
            when(notificationLogRepository.save(any())).thenAnswer(inv -> {
                NotificationLog log = inv.getArgument(0);
                finalStatus.set(log.getStatus());
                return log;
            });

            // When
            notificationService.sendNotifications(testOrder, "CREATED");

            // Then - Final save should have SENT status
            assertThat(finalStatus.get()).isEqualTo(NotificationStatus.SENT);
        }

        @Test
        @DisplayName("Should update log to FAILED on error")
        void shouldUpdateLogToFailedOnError() {
            // Given
            when(emailChannel.getChannelType()).thenReturn("email");
            when(emailChannel.isApplicable(testOrder)).thenReturn(true);
            when(emailChannel.getRecipient(testOrder)).thenReturn("test@example.com");
            when(emailChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("test@example.com", "Subject", "Body", "ORD-001", "CREATED"));

            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(false);

            doThrow(new RuntimeException("Send failed")).when(notificationSender).send(any(), any());

            // Track the final status and error message
            AtomicReference<NotificationStatus> finalStatus = new AtomicReference<>();
            AtomicReference<String> errorMessage = new AtomicReference<>();
            when(notificationLogRepository.save(any())).thenAnswer(inv -> {
                NotificationLog log = inv.getArgument(0);
                finalStatus.set(log.getStatus());
                errorMessage.set(log.getErrorMessage());
                return log;
            });

            // When
            notificationService.sendNotifications(testOrder, "CREATED");

            // Then
            assertThat(finalStatus.get()).isEqualTo(NotificationStatus.FAILED);
            assertThat(errorMessage.get()).contains("Send failed");
        }

        @Test
        @DisplayName("Should save log entry with correct order details")
        void shouldSaveLogWithCorrectOrderDetails() {
            // Given
            when(emailChannel.getChannelType()).thenReturn("email");
            when(emailChannel.isApplicable(testOrder)).thenReturn(true);
            when(emailChannel.getRecipient(testOrder)).thenReturn("test@example.com");
            when(emailChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("test@example.com", "Subject", "Body", "ORD-001", "CREATED"));

            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(false);

            // Capture log details
            AtomicReference<Long> orderId = new AtomicReference<>();
            AtomicReference<String> channel = new AtomicReference<>();
            AtomicReference<String> recipient = new AtomicReference<>();
            AtomicReference<String> eventType = new AtomicReference<>();

            when(notificationLogRepository.save(any())).thenAnswer(inv -> {
                NotificationLog log = inv.getArgument(0);
                if (orderId.get() == null) {
                    orderId.set(log.getOrderId());
                    channel.set(log.getChannel());
                    recipient.set(log.getRecipient());
                    eventType.set(log.getEventType());
                }
                return log;
            });

            // When
            notificationService.sendNotifications(testOrder, "ORDER_CREATED");

            // Then
            assertThat(orderId.get()).isEqualTo(1L);
            assertThat(channel.get()).isEqualTo("email");
            assertThat(recipient.get()).isEqualTo("test@example.com");
            assertThat(eventType.get()).isEqualTo("ORDER_CREATED");
        }
    }

    @Nested
    @DisplayName("Error Handling")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should continue to other channels when one fails")
        void shouldContinueToOtherChannelsWhenOneFails() {
            // Given
            when(emailChannel.getChannelType()).thenReturn("email");
            when(emailChannel.isApplicable(testOrder)).thenReturn(true);
            when(emailChannel.getRecipient(testOrder)).thenReturn("test@example.com");
            when(emailChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("test@example.com", "Subject", "Body", "ORD-001", "CREATED"));

            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(true);
            when(smsChannel.getRecipient(testOrder)).thenReturn("13800138000");
            when(smsChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("13800138000", "Subject", "Body", "ORD-001", "CREATED"));

            when(notificationLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // Email fails, SMS should still work
            doThrow(new RuntimeException("Email failed"))
                    .doNothing()
                    .when(notificationSender).send(anyString(), any());

            // When
            notificationService.sendNotifications(testOrder, "CREATED");

            // Then - Both channels were attempted
            verify(notificationSender).send(eq("email"), any());
            verify(notificationSender).send(eq("sms"), any());
        }

        @Test
        @DisplayName("Should truncate long error messages")
        void shouldTruncateLongErrorMessages() {
            // Given
            when(emailChannel.getChannelType()).thenReturn("email");
            when(emailChannel.isApplicable(testOrder)).thenReturn(true);
            when(emailChannel.getRecipient(testOrder)).thenReturn("test@example.com");
            when(emailChannel.buildPayload(any(), any())).thenReturn(
                    new NotificationPayload("test@example.com", "Subject", "Body", "ORD-001", "CREATED"));

            when(smsChannel.getChannelType()).thenReturn("sms");
            when(smsChannel.isApplicable(testOrder)).thenReturn(false);

            // Create a very long error message (over 500 chars)
            String longError = "Error: " + "x".repeat(600);
            doThrow(new RuntimeException(longError)).when(notificationSender).send(any(), any());

            AtomicReference<String> errorMessage = new AtomicReference<>();
            when(notificationLogRepository.save(any())).thenAnswer(inv -> {
                NotificationLog log = inv.getArgument(0);
                errorMessage.set(log.getErrorMessage());
                return log;
            });

            // When
            notificationService.sendNotifications(testOrder, "CREATED");

            // Then - Error message should be truncated to 500 chars
            assertThat(errorMessage.get()).hasSize(500);
        }
    }
}
