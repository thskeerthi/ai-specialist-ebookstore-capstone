package com.ebookstore.giftpoints;

import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.giftpoints.dto.GiftPointTransactionResponse;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link GiftPointsService}.
 */
@ExtendWith(MockitoExtension.class)
class GiftPointsServiceTest {

    @Mock private GiftPointTransactionRepository txRepository;
    @Mock private UserRepository                 userRepository;

    private GiftPointsService giftPointsService;
    private UUID              userId;
    private User              user;

    @BeforeEach
    void setUp() {
        giftPointsService = new GiftPointsService(txRepository, userRepository, 1, 100, 0.50);
        userId = UUID.randomUUID();
        user   = buildUser(userId, 500);
    }

    // ── getBalance ────────────────────────────────────────────────────────────

    @Test
    void getBalance_returnsCurrentBalance() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            assertThat(giftPointsService.getBalance()).isEqualTo(500);
        }
    }

    // ── redeemPoints ──────────────────────────────────────────────────────────

    @Test
    void redeemPoints_valid_deductsAndReturnsDiscount() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(txRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BigDecimal discount = giftPointsService.redeemPoints(userId, UUID.randomUUID(), 200, new BigDecimal("80.00"));

        assertThat(discount).isEqualByComparingTo("2.00");
        assertThat(user.getGiftPointsBalance()).isEqualTo(300);
    }

    @Test
    void redeemPoints_insufficientBalance_throwsBusinessRuleException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThatThrownBy(() ->
                giftPointsService.redeemPoints(userId, UUID.randomUUID(), 600, new BigDecimal("100.00")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Insufficient gift points");
    }

    @Test
    void redeemPoints_exceedsCap_throwsBusinessRuleException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        // Trying to redeem 500 pts = $5 on subtotal $8 (50% cap = $4)
        assertThatThrownBy(() ->
                giftPointsService.redeemPoints(userId, UUID.randomUUID(), 500, new BigDecimal("8.00")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("50%");
    }

    @Test
    void redeemPoints_zero_returnsZeroDiscount() {
        BigDecimal discount = giftPointsService.redeemPoints(userId, UUID.randomUUID(), 0, new BigDecimal("50.00"));
        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }

    // ── earnPoints ────────────────────────────────────────────────────────────

    @Test
    void earnPoints_addsToBalance() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(txRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        int earned = giftPointsService.earnPoints(userId, UUID.randomUUID(), new BigDecimal("78.50"));

        assertThat(earned).isEqualTo(78); // floor(78.50)
        assertThat(user.getGiftPointsBalance()).isEqualTo(578);
    }

    // ── refundRedeemedPoints ──────────────────────────────────────────────────

    @Test
    void refundRedeemedPoints_restoresBalance() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(txRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        giftPointsService.refundRedeemedPoints(userId, UUID.randomUUID(), 200);

        assertThat(user.getGiftPointsBalance()).isEqualTo(700);
    }

    // ── reverseEarnedPoints ───────────────────────────────────────────────────

    @Test
    void reverseEarnedPoints_deductsFromBalance() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(txRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        giftPointsService.reverseEarnedPoints(userId, UUID.randomUUID(), 78);

        assertThat(user.getGiftPointsBalance()).isEqualTo(422);
    }

    // ── adminAdjust ───────────────────────────────────────────────────────────

    @Test
    void adminAdjust_positive_creditsBalance() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(txRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        giftPointsService.adminAdjust(userId, 100, "Promotional credit");

        assertThat(user.getGiftPointsBalance()).isEqualTo(600);
    }

    @Test
    void adminAdjust_negative_debitsBalance() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(txRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        giftPointsService.adminAdjust(userId, -100, "Correction");

        assertThat(user.getGiftPointsBalance()).isEqualTo(400);
    }

    @Test
    void adminAdjust_wouldGoNegative_throwsBusinessRuleException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> giftPointsService.adminAdjust(userId, -600, "Correction"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("negative balance");
    }

    @Test
    void adminAdjust_missingDescription_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> giftPointsService.adminAdjust(userId, 100, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> giftPointsService.adminAdjust(userId, 100, "   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private User buildUser(UUID id, int balance) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail("alice@example.com");
        u.setFullName("Alice");
        u.setRole(User.Role.CUSTOMER);
        u.setGiftPointsBalance(balance);
        return u;
    }
}
