package com.ebookstore.order;

import com.ebookstore.cart.Cart;
import com.ebookstore.cart.CartItem;
import com.ebookstore.cart.CartService;
import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.InsufficientStockException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.giftpoints.GiftPointsService;
import com.ebookstore.inventory.InventoryService;
import com.ebookstore.library.EbookAccessService;
import com.ebookstore.order.dto.PlaceOrderRequest;
import com.ebookstore.payment.MockPaymentService;
import com.ebookstore.payment.PaymentTransactionRepository;
import com.ebookstore.payment.dto.PaymentResult;
import com.ebookstore.user.User;
import com.ebookstore.user.UserAddress;
import com.ebookstore.user.UserRepository;
import com.ebookstore.user.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link OrderService}.
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository              orderRepository;
    @Mock private MockPaymentService           paymentService;
    @Mock private PaymentTransactionRepository paymentTxRepository;
    @Mock private CartService                  cartService;
    @Mock private GiftPointsService            giftPointsService;
    @Mock private InventoryService             inventoryService;
    @Mock private EbookAccessService           ebookAccessService;
    @Mock private UserService                  userService;
    @Mock private UserRepository               userRepository;

    private OrderService orderService;
    private UUID         userId;
    private User         user;
    private Book         book;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        orderService = new OrderService(orderRepository, paymentService, paymentTxRepository,
                cartService, giftPointsService, inventoryService, ebookAccessService,
                userService, userRepository, objectMapper);
        userId = UUID.randomUUID();
        user   = buildUser(userId);
        book   = buildBook(new BigDecimal("29.99"));
    }

    // ── placeOrder — happy path ───────────────────────────────────────────────

    @Test
    void placeOrder_happyPath_orchestratesAllSteps() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);

            Cart cart = buildCart(user, book, 2);
            when(cartService.getCartForOrder(userId)).thenReturn(cart);
            when(inventoryService.getQuantity(book.getId())).thenReturn(10);

            UserAddress address = buildAddress(user);
            when(userService.getAddressForUser(address.getId(), userId)).thenReturn(address);

            Order savedOrder = buildOrder(userId, user);
            when(orderRepository.save(any())).thenReturn(savedOrder);
            when(orderRepository.findById(savedOrder.getId())).thenReturn(Optional.of(savedOrder));

            when(paymentService.charge(any(), any(), any()))
                    .thenReturn(PaymentResult.success("MOCK-TXN-123"));
            when(paymentTxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(giftPointsService.earnPoints(any(), any(), any())).thenReturn(59);

            PlaceOrderRequest request = new PlaceOrderRequest();
            request.setPaymentMethod(PaymentMethod.CREDIT_CARD);
            request.setGiftPointsToRedeem(0);
            request.setBillingAddressId(address.getId());

            orderService.placeOrder(request);

            verify(inventoryService).decrementStock(eq(book.getId()), anyString(), eq(2));
            verify(ebookAccessService).grantAccess(eq(user), eq(book), any());
            verify(cartService).clearCartForUser(userId);
            verify(giftPointsService).earnPoints(eq(userId), any(), any());
        }
    }

    // ── placeOrder — empty cart ───────────────────────────────────────────────

    @Test
    void placeOrder_emptyCart_throwsBusinessRuleException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart emptyCart = buildEmptyCart(user);
            when(cartService.getCartForOrder(userId)).thenReturn(emptyCart);

            PlaceOrderRequest request = new PlaceOrderRequest();
            request.setPaymentMethod(PaymentMethod.CREDIT_CARD);
            request.setBillingAddressId(UUID.randomUUID());

            assertThatThrownBy(() -> orderService.placeOrder(request))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("empty");
        }
    }

    // ── placeOrder — insufficient stock ──────────────────────────────────────

    @Test
    void placeOrder_insufficientStock_throwsInsufficientStockException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart cart = buildCart(user, book, 5);
            when(cartService.getCartForOrder(userId)).thenReturn(cart);
            when(inventoryService.getQuantity(book.getId())).thenReturn(2); // only 2 in stock

            PlaceOrderRequest request = new PlaceOrderRequest();
            request.setPaymentMethod(PaymentMethod.CREDIT_CARD);
            request.setBillingAddressId(UUID.randomUUID());

            assertThatThrownBy(() -> orderService.placeOrder(request))
                    .isInstanceOf(InsufficientStockException.class);
        }
    }

    // ── placeOrder — gift points cap exceeded ─────────────────────────────────

    @Test
    void placeOrder_giftPointsExceedCap_throwsBusinessRuleException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart cart = buildCart(user, book, 1); // subtotal = $29.99, 50% cap = $14.995
            when(cartService.getCartForOrder(userId)).thenReturn(cart);
            when(inventoryService.getQuantity(book.getId())).thenReturn(10);

            PlaceOrderRequest request = new PlaceOrderRequest();
            request.setPaymentMethod(PaymentMethod.CREDIT_CARD);
            request.setGiftPointsToRedeem(2000); // $20 discount > 50% of $29.99
            request.setBillingAddressId(UUID.randomUUID());

            assertThatThrownBy(() -> orderService.placeOrder(request))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("50%");
        }
    }

    // ── placeOrder — payment failure ──────────────────────────────────────────

    @Test
    void placeOrder_paymentFails_throwsBusinessRuleException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            Cart cart = buildCart(user, book, 1);
            when(cartService.getCartForOrder(userId)).thenReturn(cart);
            when(inventoryService.getQuantity(book.getId())).thenReturn(10);
            UserAddress address = buildAddress(user);
            when(userService.getAddressForUser(address.getId(), userId)).thenReturn(address);
            when(orderRepository.save(any())).thenAnswer(inv -> {
                Order o = inv.getArgument(0);
                ReflectionTestUtils.setField(o, "id", UUID.randomUUID());
                return o;
            });
            when(paymentService.charge(any(), any(), any()))
                    .thenReturn(PaymentResult.failure("Card declined"));

            PlaceOrderRequest request = new PlaceOrderRequest();
            request.setPaymentMethod(PaymentMethod.CREDIT_CARD);
            request.setBillingAddressId(address.getId());

            assertThatThrownBy(() -> orderService.placeOrder(request))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("Payment failed");
        }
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

    private Book buildBook(BigDecimal price) {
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
        b.setPrice(price);
        b.setAuthor(author);
        b.setCategory(cat);
        return b;
    }

    private Cart buildCart(User user, Book book, int qty) {
        Cart c = new Cart();
        ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
        c.setUser(user);
        CartItem item = new CartItem();
        ReflectionTestUtils.setField(item, "id", UUID.randomUUID());
        item.setCart(c);
        item.setBook(book);
        item.setQuantity(qty);
        List<CartItem> items = new ArrayList<>();
        items.add(item);
        ReflectionTestUtils.setField(c, "items", items);
        return c;
    }

    private Cart buildEmptyCart(User user) {
        Cart c = new Cart();
        ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
        c.setUser(user);
        ReflectionTestUtils.setField(c, "items", new ArrayList<>());
        return c;
    }

    private Order buildOrder(UUID userId, User user) {
        Order o = new Order();
        ReflectionTestUtils.setField(o, "id", UUID.randomUUID());
        o.setUser(user);
        o.setStatus(OrderStatus.PENDING);
        o.setSubtotal(new BigDecimal("59.98"));
        o.setTotalAmount(new BigDecimal("59.98"));
        o.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        o.setPaymentStatus(PaymentStatus.PAID);
        o.setCancellationDeadline(Instant.now().plus(48, ChronoUnit.HOURS));
        o.setBillingAddressSnapshot("{}");
        ReflectionTestUtils.setField(o, "items", new ArrayList<>());
        return o;
    }

    private UserAddress buildAddress(User user) {
        UserAddress a = new UserAddress();
        ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
        a.setUser(user);
        a.setAddressType(UserAddress.AddressType.BILLING);
        a.setFullName("Alice");
        a.setAddressLine1("123 Main St");
        a.setCity("Springfield");
        a.setPostalCode("12345");
        a.setCountry("USA");
        return a;
    }
}
