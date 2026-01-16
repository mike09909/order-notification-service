package com.example.notification.service;

import com.example.common.exception.NotificationException;
import com.example.notification.channel.NotificationChannel.NotificationPayload;
import com.example.notification.config.NotificationProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Service for sending notifications to external systems with retry support.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationSender {

    private final RestTemplate restTemplate;
    private final NotificationProperties properties;

    /**
     * Send notification to external system with retry.
     *
     * Retry configuration:
     * - Max attempts: 3 (configurable)
     * - Initial delay: 1 second
     * - Multiplier: 2.0 (exponential backoff)
     * - Max delay: 10 seconds
     */
    @Retryable(
            retryFor = NotificationException.class,
            maxAttemptsExpression = "${notification.retry.max-attempts:3}",
            backoff = @Backoff(
                    delayExpression = "${notification.retry.initial-interval:1000}",
                    multiplierExpression = "${notification.retry.multiplier:2.0}",
                    maxDelayExpression = "${notification.retry.max-interval:10000}"
            )
    )
    public void send(String channelType, NotificationPayload payload) {
        NotificationProperties.ChannelConfig config = properties.getChannels().get(channelType);

        if (config == null || !config.isEnabled()) {
            log.debug("Channel {} is not enabled, skipping", channelType);
            return;
        }

        String endpoint = config.getEndpoint();
        log.info("Sending {} notification to {} via {}", channelType, payload.recipient(), endpoint);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<NotificationPayload> request = new HttpEntity<>(payload, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(endpoint, request, String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new NotificationException("Failed to send notification: HTTP " + response.getStatusCode());
            }

            log.info("Notification sent successfully via {}", channelType);
        } catch (RestClientException e) {
            log.warn("Failed to send {} notification: {}", channelType, e.getMessage());
            throw new NotificationException("Failed to send notification via " + channelType, e);
        }
    }

    /**
     * Recovery method called after all retries are exhausted.
     */
    @Recover
    public void recover(NotificationException e, String channelType, NotificationPayload payload) {
        log.error("All retry attempts exhausted for {} notification to {}: {}",
                channelType, payload.recipient(), e.getMessage());
        // The caller (NotificationService) will handle updating the log status to FAILED
        throw e;
    }
}
