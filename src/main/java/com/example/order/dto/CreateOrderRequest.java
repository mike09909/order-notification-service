package com.example.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request payload for creating a new order.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Create order request")
public class CreateOrderRequest {

    @NotBlank(message = "Customer ID is required")
    @Schema(description = "Customer identifier", example = "CUST001")
    private String customerId;

    @Email(message = "Invalid email format")
    @Schema(description = "Customer email for notifications", example = "customer@example.com")
    private String customerEmail;

    @Schema(description = "Customer phone for SMS notifications", example = "13800138000")
    private String customerPhone;

    @Positive(message = "Total amount must be positive")
    @Schema(description = "Order total amount", example = "299.99")
    private BigDecimal totalAmount;

    @Schema(description = "Order description", example = "Electronics order")
    private String description;
}
