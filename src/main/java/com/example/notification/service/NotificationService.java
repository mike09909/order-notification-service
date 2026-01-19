package com.example.notification.service;

import com.example.common.constants.AppConstants;
import com.example.notification.channel.NotificationChannel;
import com.example.notification.channel.NotificationChannel.NotificationPayload;
import com.example.notification.config.NotificationProperties;
import com.example.notification.entity.NotificationLog;
import com.example.notification.entity.NotificationStatus;
import com.example.notification.repository.NotificationLogRepository;
import com.example.order.entity.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for managing notification delivery across multiple channels.
 * Handles the orchestration of notifications through email, SMS, and other configured channels.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final List<NotificationChannel> channels;
    private final NotificationSender notificationSender;
    private final NotificationLogRepository notificationLogRepository;
    private final NotificationProperties properties;

    /**
     * Sends notifications for an order through all enabled and applicable channels.
     *
     * @param order the order to notify about
     * @param eventType the type of event (e.g., CREATED, STATUS_CHANGED)
     */
    public void sendNotifications(Order order, String eventType) {
        log.info("Processing notifications for order {} (event: {})", order.getOrderNumber(), eventType);

        for (NotificationChannel channel : channels) {
            String channelType = channel.getChannelType();

            // Check if channel is enabled in configuration
            NotificationProperties.ChannelConfig config = properties.getChannels().get(channelType);
            if (config == null || !config.isEnabled()) {
                log.debug("Channel {} is not enabled, skipping", channelType);
                continue;
            }

            // Check if channel is applicable for this order
            if (!channel.isApplicable(order)) {
                log.debug("Channel {} is not applicable for order {}", channelType, order.getOrderNumber());
                continue;
            }

            sendViaChannel(channel, order, eventType);
        }
    }

    private void sendViaChannel(NotificationChannel channel, Order order, String eventType) {
        String channelType = channel.getChannelType();
        String recipient = channel.getRecipient(order);

        // Create pending log entry
        NotificationLog logEntry = createPendingLog(order, channelType, recipient, eventType);

        try {
            NotificationPayload payload = channel.buildPayload(order, eventType);
            notificationSender.send(channelType, payload);

            // Update log on success
            markAsSent(logEntry);
            log.info("Notification sent via {} to {}", channelType, recipient);

        } catch (Exception e) {
            // Update log on failure
            markAsFailed(logEntry, e.getMessage());
            log.error("Failed to send notification via {} to {}: {}", channelType, recipient, e.getMessage());
        }
    }

    @Transactional
    protected NotificationLog createPendingLog(Order order, String channel, String recipient, String eventType) {
        NotificationLog log = NotificationLog.builder()
                .orderId(order.getId())
                .channel(channel)
                .recipient(recipient)
                .eventType(eventType)
                .status(NotificationStatus.PENDING)
                .retryCount(0)
                .build();
        return notificationLogRepository.save(log);
    }

    @Transactional
    protected void markAsSent(NotificationLog logEntry) {
        logEntry.setStatus(NotificationStatus.SENT);
        logEntry.setSentAt(LocalDateTime.now());
        notificationLogRepository.save(logEntry);
    }

    @Transactional
    protected void markAsFailed(NotificationLog logEntry, String errorMessage) {
        logEntry.setStatus(NotificationStatus.FAILED);
        logEntry.setRetryCount(properties.getRetry().getMaxAttempts());
        logEntry.setErrorMessage(errorMessage != null ?
                errorMessage.substring(0, Math.min(errorMessage.length(), AppConstants.Notification.MAX_ERROR_MESSAGE_LENGTH))
                : AppConstants.Notification.UNKNOWN_ERROR);
        notificationLogRepository.save(logEntry);
    }
}
