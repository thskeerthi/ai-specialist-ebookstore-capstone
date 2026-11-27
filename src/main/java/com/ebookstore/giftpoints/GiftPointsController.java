package com.ebookstore.giftpoints;

import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.giftpoints.dto.GiftPointTransactionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Gift points endpoints for the authenticated customer.
 *
 * <ul>
 *   <li>GET /api/gift-points/balance       — current balance</li>
 *   <li>GET /api/gift-points/transactions  — paginated ledger</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/gift-points")
@Tag(name = "Gift Points", description = "Gift points balance and transaction history")
public class GiftPointsController {

    private final GiftPointsService giftPointsService;

    public GiftPointsController(GiftPointsService giftPointsService) {
        this.giftPointsService = giftPointsService;
    }

    @GetMapping("/balance")
    @Operation(summary = "Get current gift points balance")
    public ResponseEntity<Map<String, Integer>> getBalance() {
        return ResponseEntity.ok(Map.of("balance", giftPointsService.getBalance()));
    }

    @GetMapping("/transactions")
    @Operation(summary = "Paginated gift point transaction history")
    public ResponseEntity<PagedResponse<GiftPointTransactionResponse>> getTransactions(
            @Parameter(description = "Page index (0-based)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                giftPointsService.getTransactionHistory(
                        PageRequest.of(page, Math.min(size, 100))));
    }
}
