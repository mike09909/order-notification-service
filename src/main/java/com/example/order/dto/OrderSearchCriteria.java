package com.example.order.dto;

import com.example.order.entity.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * Search criteria for filtering orders.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Order search criteria")
public class OrderSearchCriteria {

    @Schema(description = "Filter by order status", example = "CREATED")
    private OrderStatus status;

    @Schema(description = "Filter by customer ID", example = "CUST001")
    private String customerId;

    @Schema(description = "Filter by order number (partial match)", example = "ORD-2026")
    private String orderNumber;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @Schema(description = "Filter orders created from this date")
    private LocalDateTime createdFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @Schema(description = "Filter orders created until this date")
    private LocalDateTime createdTo;
}
