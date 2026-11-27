package com.ebookstore.order;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.giftpoints.GiftPointTransaction;
import com.ebookstore.giftpoints.GiftPointTransactionRepository;
import com.ebookstore.giftpoints.GiftPointsService;
import com.ebookstore.inventory.InventoryService;
import com.ebookstore.library.EbookAccessService;
import com.ebookstore.order.dto.CancelOrderRequest;
import com.ebookstore.order.dto.OrderResponse;
import com.ebookstore.payment.MockPaymentService;
import com.ebookstore.payment.PaymentTransactionRepository;
import com.ebookstore.payment.dto.PaymentResult;
import com.ebookstore.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link CancellationService}.
 */
@ExtendWith(MockitoExtension.class)
class CancellationServiceTest {

    @Mock private OrderRepository                orderRepository;
    @Mock private MockPaymentService             paymentService;
    @Mock private PaymentTransactionRepository   paymentTxRepository;
    @Mock private InventoryService               inventoryService;
    @Mock private GiftPointsService              giftPointsService;
    @Mock private GiftPointTransactionRepository giftTxRepository;
    @Mock private EbookAccessService             ebookAccessService;

    @InjectMocks
    private CancellationService cancellationService;

    private UUID  userId;
    private User  user;
    private Order order;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user   = buildUser(userId);
        order  = buildOrder(userId, user, OrderStatus.PENDING,
                Instant.now().plus(47, ChronoUnit.HOURS));
    }

    // ── cancel — happy path ───────────────────────────────────────────────────

    @Test
    void cancel_withinWindow_successfullyCancels() {
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentService.refund(any(), any())).thenReturn(PaymentResult.success("MOCK-REF-1"));
        when(paymentTxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(giftTxRepository.findByOrderId(order.getId())).thenReturn(List.of());
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CancelOrderRequest req = new CancelOrderRequest();
        req.setReason("Changed my mind");

        OrderResponse response = cancellationService.cancel(order.getId(), userId, req, false);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(response.getPaymentStatus()).isEqualTo(PaymentStatus.REFUNDED);
        verify(inventoryService, times(1)).restoreStock(any(), anyInt());
        verify(ebookAccessService).revokeAccessForOrder(order.getId());
    }

    // ── cancel — wrong user ───────────────────────────────────────────────────

    @Test
    void cancel_wrongUser_throwsAccessDeniedException() {
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                cancellationService.cancel(order.getId(), UUID.randomUUID(), null, false))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ── cancel — past 48h window ──────────────────────────────────────────────

    @Test
    void cancel_pastDeadline_throwsBusinessRuleException() {
        order = buildOrder(userId, user, OrderStatus.PENDING,
                Instant.now().minus(1, ChronoUnit.HOURS)); // deadline passed
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                cancellationService.cancel(order.getId(), userId, null, false))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("window");
    }

    // ── cancel — SHIPPED status ───────────────────────────────────────────────

    @Test
    void cancel_shippedOrder_throwsBusinessRuleException() {
        order = buildOrder(userId, user, OrderStatus.SHIPPED,
                Instant.now().plus(10, ChronoUnit.HOURS));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                cancellationService.cancel(order.getId(), userId, null, false))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("SHIPPED");
    }

    // ── cancel — already CANCELLED ───────────────────────────────────────────

    @Test
    void cancel_alreadyCancelled_throwsBusinessRuleException() {
        order = buildOrder(userId, user, OrderStatus.CANCELLED,
                Instant.now().plus(10, ChronoUnit.HOURS));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                cancellationService.cancel(order.getId(), userId, null, false))
                .isInstanceOf(BusinessRuleException.class);
    }

    // ── cancel — admin bypasses deadline ─────────────────────────────────────

    @Test
    void cancel_byAdmin_bypassesDeadline() {
        order = buildOrder(userId, user, OrderStatus.PENDING,
                Instant.now().minus(1, ChronoUnit.HOURS)); // deadline passed
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentService.refund(any(), any())).thenReturn(PaymentResult.success("REF"));
        when(paymentTxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(giftTxRepository.findByOrderId(order.getId())).thenReturn(List.of());
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Admin with any userId, byAdmin=true
        assertThatCode(() ->
                cancellationService.cancel(order.getId(), UUID.randomUUID(), null, true))
                .doesNotThrowAnyException();
    }

    // ── cancel — gift points reversal ─────────────────────────────────────────

    @Test
    void cancel_withGiftPoints_reversesAndRefunds() {
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentService.refund(any(), any())).thenReturn(PaymentResult.success("REF"));
        when(paymentTxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Earned 50 pts, redeemed 100 pts
        GiftPointTransaction earned   = buildGiftTx(GiftPointTransaction.TransactionType.EARNED, 50);
        GiftPointTransaction redeemed = buildGiftTx(GiftPointTransaction.TransactionType.REDEEMED, -100);
        when(giftTxRepository.findByOrderId(order.getId())).thenReturn(List.of(earned, redeemed));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        cancellationService.cancel(order.getId(), userId, null, false);

        verify(giftPointsService).reverseEarnedPoints(eq(userId), any(), eq(50));
        verify(giftPointsService).refundRedeemedPoints(eq(userId), any(), eq(100));
    }

    // ── cancel — not found ────────────────────────────────────────────────────

    @Test
    void cancel_orderNotFound_throwsResourceNotFoundException() {
        when(orderRepository.findById(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                cancellationService.cancel(UUID.randomUUID(), userId, null, false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private User buildUser(UUID id) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail("alice@example.com");
        u.setFullName("Alice");
        u.setRole(User.Role.CUSTOMER);
        return u;
    }

    private Book buildBook() {
        Author author = new Author();
        ReflectionTestUtils.setField(author, "id", UUID.randomUUID());
        author.setName("Author");
        Category cat = new Category();
        ReflectionTestUtils.setField(cat, "id", UUID.randomUUID());
        cat.setName("Cat");
        Book b = new Book();
        ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
        b.setTitle("Test Book");
        b.setIsbn("9780000000001");
        b.setPrice(new BigDecimal("29.99"));
        b.setAuthor(author);
        b.setCategory(cat);
        return b;
    }

    private Order buildOrder(UUID userId, User user, OrderStatus status, Instant deadline) {
        Book book = buildBook();
        Order o = new Order();
        ReflectionTestUtils.setField(o, "id", UUID.randomUUID());
        o.setUser(user);
        o.setStatus(status);
        o.setSubtotal(new BigDecimal("29.99"));
        o.setTotalAmount(new BigDecimal("29.99"));
        o.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        o.setPaymentStatus(PaymentStatus.PAID);
        o.setCancellationDeadline(deadline);
        o.setBillingAddressSnapshot("{}");

        OrderItem item = new OrderItem();
        ReflectionTestUtils.setField(item, "id", UUID.randomUUID());
        item.setOrder(o);
        item.setBook(book);
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("29.99"));
        item.setLineTotal(new BigDecimal("29.99"));
        List<OrderItem> items = new ArrayList<>();
        items.add(item);
        ReflectionTestUtils.setField(o, "items", items);
        return o;
    }

    private GiftPointTransaction buildGiftTx(GiftPointTransaction.TransactionType type, int points) {
        GiftPointTransaction tx = new GiftPointTransaction();
        ReflectionTestUtils.setField(tx, "id", UUID.randomUUID());
        tx.setUser(user);
        tx.setType(type);
        tx.setPoints(points);
        return tx;
    }
}
