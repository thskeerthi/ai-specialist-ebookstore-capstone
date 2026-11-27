package com.ebookstore.order;

import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.giftpoints.GiftPointTransaction;
import com.ebookstore.giftpoints.GiftPointTransactionRepository;
import com.ebookstore.giftpoints.GiftPointsService;
import com.ebookstore.inventory.InventoryService;
import com.ebookstore.library.EbookAccessService;
import com.ebookstore.order.dto.CancelOrderRequest;
import com.ebookstore.order.dto.OrderResponse;
import com.ebookstore.payment.PaymentService;
import com.ebookstore.payment.PaymentTransaction;
import com.ebookstore.payment.PaymentTransactionRepository;
import com.ebookstore.payment.dto.PaymentResult;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Handles the 48-hour order cancellation workflow (design §6.3).
 *
 * <p>On successful cancellation:
 * <ol>
 *   <li>Set status = CANCELLED</li>
 *   <li>Set payment_status = REFUNDED</li>
 *   <li>Persist REFUND PaymentTransaction</li>
 *   <li>Restore inventory</li>
 *   <li>Reverse earned points</li>
 *   <li>Refund redeemed points</li>
 *   <li>Revoke ebook access</li>
 * </ol>
 */
@Service
@Transactional
public class CancellationService {

    private final OrderRepository                orderRepository;
    private final PaymentService                 paymentService;
    private final PaymentTransactionRepository   paymentTxRepository;
    private final InventoryService               inventoryService;
    private final GiftPointsService              giftPointsService;
    private final GiftPointTransactionRepository giftTxRepository;
    private final EbookAccessService             ebookAccessService;

    public CancellationService(
            OrderRepository orderRepository,
            PaymentService paymentService,
            PaymentTransactionRepository paymentTxRepository,
            InventoryService inventoryService,
            GiftPointsService giftPointsService,
            GiftPointTransactionRepository giftTxRepository,
            EbookAccessService ebookAccessService) {

        this.orderRepository     = orderRepository;
        this.paymentService      = paymentService;
        this.paymentTxRepository = paymentTxRepository;
        this.inventoryService    = inventoryService;
        this.giftPointsService   = giftPointsService;
        this.giftTxRepository    = giftTxRepository;
        this.ebookAccessService  = ebookAccessService;
    }

    /**
     * Cancels the order on behalf of the specified user.
     *
     * @param orderId   order to cancel
     * @param userId    authenticated user requesting the cancellation
     * @param request   cancellation reason (may be null)
     * @param byAdmin   if {@code true} the 48-hour window check is bypassed
     *                  (admin can cancel PENDING/CONFIRMED at any time per §9 assumption 6)
     * @return updated order response
     * @throws AccessDeniedException     if the order belongs to a different customer
     * @throws BusinessRuleException     if the status or deadline prevents cancellation
     */
    public OrderResponse cancel(UUID orderId, UUID userId, CancelOrderRequest request, boolean byAdmin) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        // ── Check 1: ownership ────────────────────────────────────────────────
        if (!byAdmin && !order.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You can only cancel your own orders");
        }

        // ── Check 2: status must be PENDING or CONFIRMED ──────────────────────
        if (order.getStatus() == OrderStatus.SHIPPED
                || order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.CANCELLED) {
            throw new BusinessRuleException(
                    "Order cannot be cancelled in status: " + order.getStatus());
        }

        // ── Check 3: 48-hour deadline (customer only) ─────────────────────────
        if (!byAdmin && Instant.now().isAfter(order.getCancellationDeadline())) {
            throw new BusinessRuleException(
                    "Cancellation window has expired (48-hour limit)");
        }

        // ── Step 1: Mark cancelled ────────────────────────────────────────────
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());
        order.setCancellationReason(request != null ? request.getReason() : null);
        order.setPaymentStatus(PaymentStatus.REFUNDED);

        // ── Step 2: Refund payment ────────────────────────────────────────────
        PaymentResult refundResult = paymentService.refund(order.getId(), order.getTotalAmount());
        PaymentTransaction refundTx = new PaymentTransaction();
        refundTx.setOrderId(order.getId());
        refundTx.setType(PaymentTransaction.TransactionType.REFUND);
        refundTx.setPaymentMethod(order.getPaymentMethod());
        refundTx.setAmount(order.getTotalAmount());
        refundTx.setStatus(PaymentTransaction.TransactionStatus.REFUNDED);
        refundTx.setGatewayReference(refundResult.getGatewayReference());
        paymentTxRepository.save(refundTx);

        // ── Step 3: Restore inventory ─────────────────────────────────────────
        for (OrderItem item : order.getItems()) {
            inventoryService.restoreStock(item.getBook().getId(), item.getQuantity());
        }

        // ── Steps 4+5: Reverse earned points + refund redeemed points ─────────
        // Find the EARNED and REDEEMED transactions for this order
        List<GiftPointTransaction> giftTxs = giftTxRepository.findByOrderId(order.getId());

        int pointsEarned   = giftTxs.stream()
                .filter(t -> t.getType() == GiftPointTransaction.TransactionType.EARNED)
                .mapToInt(GiftPointTransaction::getPoints).sum();
        int pointsRedeemed = giftTxs.stream()
                .filter(t -> t.getType() == GiftPointTransaction.TransactionType.REDEEMED)
                .mapToInt(t -> Math.abs(t.getPoints())).sum();

        UUID orderUserId = order.getUser().getId();
        if (pointsEarned > 0) {
            giftPointsService.reverseEarnedPoints(orderUserId, order.getId(), pointsEarned);
        }
        if (pointsRedeemed > 0) {
            giftPointsService.refundRedeemedPoints(orderUserId, order.getId(), pointsRedeemed);
        }

        // ── Step 6: Revoke ebook access ───────────────────────────────────────
        ebookAccessService.revokeAccessForOrder(order.getId());

        return new OrderResponse(orderRepository.save(order));
    }
}
