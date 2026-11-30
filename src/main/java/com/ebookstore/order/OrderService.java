package com.ebookstore.order;

import com.ebookstore.cart.Cart;
import com.ebookstore.cart.CartItem;
import com.ebookstore.cart.CartService;
import com.ebookstore.cart.dto.AddToCartRequest;
import com.ebookstore.cart.dto.CartResponse;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.InsufficientStockException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.giftpoints.GiftPointsService;
import com.ebookstore.inventory.InventoryService;
import com.ebookstore.library.EbookAccessService;
import com.ebookstore.order.dto.OrderResponse;
import com.ebookstore.order.dto.OrderSummaryResponse;
import com.ebookstore.order.dto.PlaceOrderRequest;
import com.ebookstore.payment.PaymentService;
import com.ebookstore.payment.PaymentTransaction;
import com.ebookstore.payment.PaymentTransactionRepository;
import com.ebookstore.payment.dto.PaymentResult;
import com.ebookstore.user.UserAddress;
import com.ebookstore.user.UserRepository;
import com.ebookstore.user.UserService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Orchestrates the full order placement workflow (design §6.1):
 *
 * <ol>
 *   <li>Load cart — validate not empty</li>
 *   <li>Check inventory — reject with 409 if insufficient</li>
 *   <li>Validate gift-points redemption</li>
 *   <li>Calculate totals</li>
 *   <li>Capture billing address snapshot (JSON)</li>
 *   <li>Persist Order (PENDING)</li>
 *   <li>Persist OrderItems (price snapshot)</li>
 *   <li>Charge via MockPaymentService</li>
 *   <li>Deduct redeemed gift points</li>
 *   <li>Earn gift points</li>
 *   <li>Decrement inventory</li>
 *   <li>Grant ebook access</li>
 *   <li>Clear cart</li>
 * </ol>
 *
 * <p>All 13 steps execute within a single {@code @Transactional} boundary.
 */
@Service
@Transactional
public class OrderService {

    private final OrderRepository              orderRepository;
    private final PaymentService               paymentService;
    private final PaymentTransactionRepository paymentTxRepository;
    private final CartService                  cartService;
    private final GiftPointsService            giftPointsService;
    private final InventoryService             inventoryService;
    private final EbookAccessService           ebookAccessService;
    private final UserService                  userService;
    private final UserRepository               userRepository;
    private final ObjectMapper                 objectMapper;

    public OrderService(OrderRepository orderRepository,
                        PaymentService paymentService,
                        PaymentTransactionRepository paymentTxRepository,
                        CartService cartService,
                        GiftPointsService giftPointsService,
                        InventoryService inventoryService,
                        EbookAccessService ebookAccessService,
                        UserService userService,
                        UserRepository userRepository,
                        ObjectMapper objectMapper) {
        this.orderRepository      = orderRepository;
        this.paymentService       = paymentService;
        this.paymentTxRepository  = paymentTxRepository;
        this.cartService          = cartService;
        this.giftPointsService    = giftPointsService;
        this.inventoryService     = inventoryService;
        this.ebookAccessService   = ebookAccessService;
        this.userService          = userService;
        this.userRepository       = userRepository;
        this.objectMapper         = objectMapper;
    }

    // ── Place order ───────────────────────────────────────────────────────────

    /**
     * Places an order from the authenticated user's cart.
     *
     * @throws BusinessRuleException     for cart-empty or gift-points violations
     * @throws InsufficientStockException if any book has insufficient stock
     */
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();

        // ── Step 1: Load cart ─────────────────────────────────────────────────
        Cart cart = cartService.getCartForOrder(userId);
        if (cart.getItems().isEmpty()) {
            throw new BusinessRuleException("Cannot place order: cart is empty");
        }

        // ── Step 2: Check inventory ───────────────────────────────────────────
        for (CartItem item : cart.getItems()) {
            int available = inventoryService.getQuantity(item.getBook().getId());
            if (available < item.getQuantity()) {
                throw new InsufficientStockException(
                        item.getBook().getTitle(), item.getQuantity(), available);
            }
        }

        // ── Step 3+4: Gift points validation + totals ─────────────────────────
        BigDecimal subtotal = cart.getItems().stream()
                .map(i -> i.getBook().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // F-01 fix: compute pointsDiscount here so totalAmount is correct before
        // the payment charge in step 8. Full ledger deduction still happens at step 9.
        int pointsToRedeem = request.getGiftPointsToRedeem();
        BigDecimal pointsDiscount = BigDecimal.ZERO;
        if (pointsToRedeem > 0) {
            // Validate cap: max 50% of subtotal
            BigDecimal maxDiscount = subtotal.multiply(BigDecimal.valueOf(0.50));
            BigDecimal candidateDiscount = BigDecimal.valueOf(pointsToRedeem)
                    .divide(BigDecimal.valueOf(100));
            if (candidateDiscount.compareTo(maxDiscount) > 0) {
                throw new BusinessRuleException(
                        "Gift points redemption exceeds 50% of subtotal cap");
            }
            pointsDiscount = candidateDiscount;  // apply discount before charge
        }
        BigDecimal totalAmount = subtotal.subtract(pointsDiscount);

        // ── Step 5: Capture billing address snapshot ──────────────────────────
        UserAddress address = userService.getAddressForUser(request.getBillingAddressId(), userId);
        String snapshot = serializeAddress(address);

        // ── Step 6: Persist Order ─────────────────────────────────────────────
        Order order = new Order();
        order.setUser(cart.getUser());
        order.setStatus(OrderStatus.PENDING);
        order.setSubtotal(subtotal);
        order.setGiftPointsUsed(pointsToRedeem);
        order.setGiftPointsDiscount(pointsDiscount);
        order.setTotalAmount(totalAmount);
        order.setPaymentMethod(request.getPaymentMethod());
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setBillingAddressSnapshot(snapshot);
        order.setCancellationDeadline(Instant.now().plus(48, ChronoUnit.HOURS));
        order = orderRepository.save(order);

        // ── Step 7: Persist OrderItems ────────────────────────────────────────
        for (CartItem cartItem : cart.getItems()) {
            BigDecimal unitPrice = cartItem.getBook().getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setBook(cartItem.getBook());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(unitPrice);
            orderItem.setLineTotal(lineTotal);
            order.getItems().add(orderItem);
        }
        order = orderRepository.save(order);

        // ── Step 8: Charge payment ────────────────────────────────────────────
        PaymentResult chargeResult = paymentService.charge(order.getId(), totalAmount, request.getPaymentMethod());
        if (!chargeResult.isSuccess()) {
            throw new BusinessRuleException("Payment failed: " + chargeResult.getFailureReason());
        }
        recordPaymentTransaction(order.getId(), PaymentTransaction.TransactionType.CHARGE,
                request.getPaymentMethod(), totalAmount, chargeResult);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaymentReference(chargeResult.getGatewayReference());
        order = orderRepository.save(order);

        // ── Step 9: Deduct redeemed gift points ───────────────────────────────
        if (pointsToRedeem > 0) {
            pointsDiscount = giftPointsService.redeemPoints(userId, order.getId(), pointsToRedeem, subtotal);
            // Update order with actual discount (re-calculate total)
            totalAmount = subtotal.subtract(pointsDiscount);
            order.setGiftPointsDiscount(pointsDiscount);
            order.setTotalAmount(totalAmount);
            order = orderRepository.save(order);
        }

        // ── Step 10: Earn gift points ─────────────────────────────────────────
        giftPointsService.earnPoints(userId, order.getId(), order.getTotalAmount());

        // ── Step 11: Decrement inventory ──────────────────────────────────────
        for (CartItem cartItem : cart.getItems()) {
            inventoryService.decrementStock(
                    cartItem.getBook().getId(),
                    cartItem.getBook().getTitle(),
                    cartItem.getQuantity());
        }

        // ── Step 12: Grant ebook access ───────────────────────────────────────
        for (CartItem cartItem : cart.getItems()) {
            ebookAccessService.grantAccess(order.getUser(), cartItem.getBook(), order.getId());
        }

        // ── Step 13: Clear cart ───────────────────────────────────────────────
        cartService.clearCartForUser(userId);

        return new OrderResponse(orderRepository.findById(order.getId()).orElseThrow());
    }

    // ── Query operations ──────────────────────────────────────────────────────

    /** Paginated order history for the authenticated user. */
    @Transactional(readOnly = true)
    public PagedResponse<OrderSummaryResponse> getMyOrders(Pageable pageable) {
        UUID userId = SecurityUtils.getCurrentUserId();
        return new PagedResponse<>(
                orderRepository.findByUserIdOrderByOrderedAtDesc(userId, pageable)
                        .map(OrderSummaryResponse::new));
    }

    /** Full order detail — only the owner may view their order. */
    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID orderId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        return new OrderResponse(order);
    }

    // ── Reorder ───────────────────────────────────────────────────────────────

    /**
     * Copies each item from an existing order back into the caller's cart.
     * F-10 fix: "Buy Again" / reorder shortcut.
     *
     * @param orderId the order to repeat
     * @return the updated cart
     * @throws ResourceNotFoundException if the order does not belong to the caller
     */
    public CartResponse reorder(UUID orderId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Order source = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        for (OrderItem item : source.getItems()) {
            AddToCartRequest req = new AddToCartRequest();
            req.setBookId(item.getBook().getId());
            req.setQuantity(item.getQuantity());
            cartService.addItem(req);
        }

        return cartService.getCart();
    }

    // ── Admin operations ──────────────────────────────────────────────────────

    /** Paginated list of all orders, optionally filtered by status (admin). */
    @Transactional(readOnly = true)
    public PagedResponse<OrderSummaryResponse> listAllOrders(OrderStatus status, Pageable pageable) {
        return new PagedResponse<>(
                orderRepository.findAllFiltered(status, pageable)
                        .map(OrderSummaryResponse::new));
    }

    /** Full order detail for any order (admin — no ownership check). */
    @Transactional(readOnly = true)
    public OrderResponse getOrderAdmin(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        return new OrderResponse(order);
    }

    /**
     * Advances an order to the given status.
     *
     * <p>Valid admin transitions (§6.2):
     * <pre>PENDING → CONFIRMED → SHIPPED → DELIVERED</pre>
     *
     * @throws BusinessRuleException if the transition is invalid
     */
    public OrderResponse advanceStatus(UUID orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        OrderStatus current = order.getStatus();
        boolean valid = switch (current) {
            case PENDING   -> newStatus == OrderStatus.CONFIRMED;
            case CONFIRMED -> newStatus == OrderStatus.SHIPPED;
            case SHIPPED   -> newStatus == OrderStatus.DELIVERED;
            default        -> false;
        };
        if (!valid) {
            throw new BusinessRuleException(
                    "Cannot transition order from " + current + " to " + newStatus);
        }
        order.setStatus(newStatus);
        return new OrderResponse(orderRepository.save(order));
    }

    /**
     * Enables or disables a user account (admin).
     *
     * @throws ResourceNotFoundException if the user does not exist
     */
    public void setUserEnabled(UUID userId, boolean enabled) {
        int updated = userRepository.setEnabled(userId, enabled);
        if (updated == 0) {
            throw new ResourceNotFoundException("User", "id", userId);
        }
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private void recordPaymentTransaction(UUID orderId,
                                          PaymentTransaction.TransactionType type,
                                          com.ebookstore.order.PaymentMethod method,
                                          BigDecimal amount,
                                          PaymentResult result) {
        PaymentTransaction tx = new PaymentTransaction();
        tx.setOrderId(orderId);
        tx.setType(type);
        tx.setPaymentMethod(method);
        tx.setAmount(amount);
        tx.setStatus(result.isSuccess()
                ? PaymentTransaction.TransactionStatus.SUCCESS
                : PaymentTransaction.TransactionStatus.FAILED);
        tx.setGatewayReference(result.getGatewayReference());
        tx.setFailureReason(result.getFailureReason());
        paymentTxRepository.save(tx);
    }

    private String serializeAddress(UserAddress address) {
        try {
            return objectMapper.writeValueAsString(address);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize billing address", e);
        }
    }
}
