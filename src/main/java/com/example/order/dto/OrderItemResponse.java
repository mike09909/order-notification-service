package com.example.order.dto;

import com.example.order.entity.OrderItem;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Response payload for an order item.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Order item response")
public class OrderItemResponse {

    @Schema(description = "Item ID")
    private Long id;

    @Schema(description = "Product identifier", example = "PROD001")
    private String productId;

    @Schema(description = "Product name", example = "Wireless Mouse")
    private String productName;

    @Schema(description = "Quantity ordered", example = "2")
    private Integer quantity;

    @Schema(description = "Price per unit", example = "29.99")
    private BigDecimal unitPrice;

    @Schema(description = "Subtotal (quantity x unitPrice)", example = "59.98")
    private BigDecimal subtotal;

    /**
     * Convert entity to response DTO.
     */
    public static OrderItemResponse fromEntity(OrderItem item) {
        return OrderItemResponse.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .productName(item.getProductName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .build();
    }
}
