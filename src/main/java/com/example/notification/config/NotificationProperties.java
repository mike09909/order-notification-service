package com.example.notification.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * Configuration properties for notification channels.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "notification")
public class NotificationProperties {

    private Map<String, ChannelConfig> channels = new HashMap<>();
    private RetryConfig retry = new RetryConfig();

    @Data
    public static class ChannelConfig {
        private boolean enabled = true;
        private String endpoint;
    }

    @Data
    public static class RetryConfig {
        private int maxAttempts = 3;
        private long initialInterval = 1000;
        private double multiplier = 2.0;
        private long maxInterval = 10000;
    }
}
