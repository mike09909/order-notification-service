package com.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Main application class for Order Processing and Notification System.
 *
 * Features:
 * - Order management with lifecycle control
 * - Multi-channel notification system
 * - JWT-based authentication
 * - Event-driven architecture
 */
@SpringBootApplication
@EnableAsync
@EnableRetry
public class OrderNotificationApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderNotificationApplication.class, args);
    }
}
