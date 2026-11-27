package com.ebookstore.giftpoints;

import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.giftpoints.dto.GiftPointTransactionResponse;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Business logic for the gift-points ledger.
 *
 * <p>Every point movement writes an immutable {@link GiftPointTransaction} row
 * and updates {@link User#getGiftPointsBalance()} within the same transaction.
 * The {@code @Version} optimistic lock on {@link User} prevents lost-update races.
 *
 * <p>Rates (configurable via {@code application.yml}):
 * <ul>
 *   <li>Earn: 1 point per $1 of {@code totalAmount} (floor)</li>
 *   <li>Redeem: 100 points = $1.00 discount</li>
 *   <li>Cap: redemption discount ≤ 50% of subtotal</li>
 * </ul>
 */
@Service
@Transactional
public class GiftPointsService {

    private final GiftPointTransactionRepository txRepository;
    private final UserRepository                 userRepository;

    /** Points per $1 earned — default 1. */
    private final int    earnRatePointsPerDollar;
    /** Points needed to get $1 discount — default 100. */
    private final int    redeemPointsPerDollar;
    /** Max fraction of subtotal that can be covered by points — default 0.50. */
    private final double maxRedemptionFraction;

    public GiftPointsService(
            GiftPointTransactionRepository txRepository,
            UserRepository userRepository,
            @Value("${app.gift-points.earn-rate:1}")             int    earnRatePointsPerDollar,
            @Value("${app.gift-points.redeem-points-per-dollar:100}") int redeemPointsPerDollar,
            @Value("${app.gift-points.max-redemption-fraction:0.50}") double maxRedemptionFraction) {

        this.txRepository              = txRepository;
        this.userRepository            = userRepository;
        this.earnRatePointsPerDollar   = earnRatePointsPerDollar;
        this.redeemPointsPerDollar     = redeemPointsPerDollar;
        this.maxRedemptionFraction     = maxRedemptionFraction;
    }

    // ── Public read operations ────────────────────────────────────────────────

    /** Current balance for the authenticated user. */
    @Transactional(readOnly = true)
    public int getBalance() {
        return loadCurrentUser().getGiftPointsBalance();
    }

    /** Paginated transaction history for the authenticated user. */
    @Transactional(readOnly = true)
    public PagedResponse<GiftPointTransactionResponse> getTransactionHistory(Pageable pageable) {
        UUID userId = SecurityUtils.getCurrentUserId();
        return new PagedResponse<>(
                txRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                        .map(GiftPointTransactionResponse::new));
    }

    // ── Order-flow operations (called by OrderService) ────────────────────────

    /**
     * Validates and applies gift-points redemption during checkout.
     *
     * @param userId           user placing the order
     * @param orderId          order being placed
     * @param pointsToRedeem   points the customer wants to apply
     * @param subtotal         order subtotal (before discount)
     * @return discount amount in dollars
     * @throws BusinessRuleException if balance insufficient or cap exceeded
     */
    public BigDecimal redeemPoints(UUID userId, UUID orderId, int pointsToRedeem, BigDecimal subtotal) {
        if (pointsToRedeem <= 0) return BigDecimal.ZERO;

        User user = loadUser(userId);
        if (user.getGiftPointsBalance() < pointsToRedeem) {
            throw new BusinessRuleException(
                    "Insufficient gift points: balance " + user.getGiftPointsBalance()
                    + ", requested " + pointsToRedeem);
        }
        BigDecimal discount  = BigDecimal.valueOf(pointsToRedeem).divide(BigDecimal.valueOf(redeemPointsPerDollar));
        BigDecimal maxDiscount = subtotal.multiply(BigDecimal.valueOf(maxRedemptionFraction));
        if (discount.compareTo(maxDiscount) > 0) {
            throw new BusinessRuleException(
                    "Gift points redemption exceeds 50% of subtotal cap. Max allowed: "
                    + maxDiscount.toPlainString());
        }
        user.setGiftPointsBalance(user.getGiftPointsBalance() - pointsToRedeem);
        userRepository.save(user);
        recordTransaction(user, orderId, GiftPointTransaction.TransactionType.REDEEMED,
                -pointsToRedeem, "Redeemed at checkout");
        return discount;
    }

    /**
     * Awards earned points after a successful order payment.
     *
     * @param userId      user who placed the order
     * @param orderId     order UUID
     * @param totalAmount total charged amount (after discount)
     * @return points awarded
     */
    public int earnPoints(UUID userId, UUID orderId, BigDecimal totalAmount) {
        int points = totalAmount.intValue() * earnRatePointsPerDollar; // floor via intValue
        if (points <= 0) return 0;
        User user = loadUser(userId);
        user.setGiftPointsBalance(user.getGiftPointsBalance() + points);
        userRepository.save(user);
        recordTransaction(user, orderId, GiftPointTransaction.TransactionType.EARNED,
                points, "Earned on order");
        return points;
    }

    /**
     * Refunds redeemed points on order cancellation.
     *
     * @param userId         user whose order was cancelled
     * @param orderId        cancelled order UUID
     * @param pointsRedeemed points originally redeemed on that order
     */
    public void refundRedeemedPoints(UUID userId, UUID orderId, int pointsRedeemed) {
        if (pointsRedeemed <= 0) return;
        User user = loadUser(userId);
        user.setGiftPointsBalance(user.getGiftPointsBalance() + pointsRedeemed);
        userRepository.save(user);
        recordTransaction(user, orderId, GiftPointTransaction.TransactionType.REFUNDED,
                pointsRedeemed, "Refund on cancellation");
    }

    /**
     * Reverses points earned on a cancelled order (negative ADJUSTMENT).
     *
     * @param userId       user whose order was cancelled
     * @param orderId      cancelled order UUID
     * @param pointsEarned points originally earned on that order
     */
    public void reverseEarnedPoints(UUID userId, UUID orderId, int pointsEarned) {
        if (pointsEarned <= 0) return;
        User user = loadUser(userId);
        user.setGiftPointsBalance(user.getGiftPointsBalance() - pointsEarned);
        userRepository.save(user);
        recordTransaction(user, orderId, GiftPointTransaction.TransactionType.ADJUSTMENT,
                -pointsEarned, "Earned points reversed on cancellation");
    }

    /**
     * Admin-only manual credit or debit adjustment.
     *
     * @param userId      target user UUID
     * @param points      positive = credit, negative = debit
     * @param description mandatory description
     */
    public void adminAdjust(UUID userId, int points, String description) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description is required for admin adjustment");
        }
        User user = loadUser(userId);
        int newBalance = user.getGiftPointsBalance() + points;
        if (newBalance < 0) {
            throw new BusinessRuleException("Adjustment would result in negative balance");
        }
        user.setGiftPointsBalance(newBalance);
        userRepository.save(user);
        recordTransaction(user, null, GiftPointTransaction.TransactionType.ADJUSTMENT,
                points, description);
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private User loadCurrentUser() {
        UUID userId = SecurityUtils.getCurrentUserId();
        return loadUser(userId);
    }

    private User loadUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }

    private void recordTransaction(User user, UUID orderId,
                                   GiftPointTransaction.TransactionType type,
                                   int points, String description) {
        GiftPointTransaction tx = new GiftPointTransaction();
        tx.setUser(user);
        tx.setOrderId(orderId);
        tx.setType(type);
        tx.setPoints(points);
        tx.setDescription(description);
        txRepository.save(tx);
    }
}
