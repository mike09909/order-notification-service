package com.example.common.constants;

/**
 * Application-wide constants to avoid magic numbers and hardcoded strings.
 */
public final class AppConstants {

    private AppConstants() {
        // Prevent instantiation
    }

    /**
     * Event type constants for order lifecycle events.
     */
    public static final class EventType {
        public static final String CREATED = "CREATED";
        public static final String STATUS_CHANGED = "STATUS_CHANGED";

        private EventType() {}
    }

    /**
     * Security-related constants.
     */
    public static final class Security {
        public static final String BEARER_PREFIX = "Bearer ";
        public static final String AUTH_HEADER = "Authorization";
        public static final String TOKEN_TYPE = "Bearer";
        public static final int BEARER_PREFIX_LENGTH = 7;

        private Security() {}
    }

    /**
     * Notification-related constants.
     */
    public static final class Notification {
        public static final int MAX_ERROR_MESSAGE_LENGTH = 500;
        public static final String UNKNOWN_ERROR = "Unknown error";

        private Notification() {}
    }

    /**
     * Thread pool configuration constants.
     */
    public static final class ThreadPool {
        public static final int CORE_POOL_SIZE = 2;
        public static final int MAX_POOL_SIZE = 10;
        public static final int QUEUE_CAPACITY = 25;
        public static final String NOTIFICATION_THREAD_PREFIX = "Notification-";

        private ThreadPool() {}
    }

    /**
     * Order number format constants.
     */
    public static final class OrderFormat {
        public static final String ORDER_NUMBER_PREFIX = "ORD";
        public static final String ORDER_NUMBER_PATTERN = "ORD-%s-%04d";
        public static final String DATE_FORMAT = "yyyyMMdd";

        private OrderFormat() {}
    }
}
