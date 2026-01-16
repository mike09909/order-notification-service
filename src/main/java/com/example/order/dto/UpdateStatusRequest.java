package com.example.order.dto;

import com.example.order.entity.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for updating order status.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Update order status request")
public class UpdateStatusRequest {

    @NotNull(message = "Status is required")
    @Schema(description = "New order status", example = "COMPLETED")
    private OrderStatus status;
}
