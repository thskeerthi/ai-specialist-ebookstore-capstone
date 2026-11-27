package com.ebookstore.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request body for cancelling an order.
 */
@Schema(description = "Cancel an order")
public class CancelOrderRequest {

    @Schema(description = "Reason for cancellation", nullable = true)
    private String reason;

    public String getReason()           { return reason; }
    public void setReason(String reason){ this.reason = reason; }
}
