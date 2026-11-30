package com.ebookstore.order;

import com.ebookstore.cart.dto.CartResponse;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.order.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Order placement and management endpoints — all require a valid Bearer token.
 *
 * <ul>
 *   <li>POST /api/orders              — place order</li>
 *   <li>GET  /api/orders              — paginated own order history</li>
 *   <li>GET  /api/orders/{id}         — order detail</li>
 *   <li>POST /api/orders/{id}/cancel  — cancel order</li>
 *   <li>POST /api/orders/{id}/reorder — copy items back into cart (F-10)</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders", description = "Order placement and management")
public class OrderController {

    private final OrderService       orderService;
    private final CancellationService cancellationService;

    public OrderController(OrderService orderService, CancellationService cancellationService) {
        this.orderService        = orderService;
        this.cancellationService = cancellationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Place an order from the current cart")
    public ResponseEntity<OrderResponse> placeOrder(
            @Valid @RequestBody PlaceOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder(request));
    }

    @GetMapping
    @Operation(summary = "Paginated own order history")
    public ResponseEntity<PagedResponse<OrderSummaryResponse>> getMyOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(orderService.getMyOrders(PageRequest.of(page, Math.min(size, 100))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order detail by ID")
    public ResponseEntity<OrderResponse> getOrder(
            @Parameter(description = "Order UUID") @PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getOrder(id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel an order (enforces 48-hour window and status check)")
    public ResponseEntity<OrderResponse> cancelOrder(
            @Parameter(description = "Order UUID") @PathVariable UUID id,
            @RequestBody(required = false) CancelOrderRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(
                cancellationService.cancel(id, userId, request, false));
    }

    @PostMapping("/{id}/reorder")
    @Operation(summary = "Re-add all items from a past order back into the cart (buy again)")
    public ResponseEntity<CartResponse> reorder(
            @Parameter(description = "Order UUID") @PathVariable UUID id) {
        return ResponseEntity.ok(orderService.reorder(id));
    }
}
