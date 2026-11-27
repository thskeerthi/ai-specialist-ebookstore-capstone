package com.ebookstore.cart;

import com.ebookstore.cart.dto.*;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Business logic for the shopping cart.
 *
 * <p>The cart is created lazily on first item addition. Each book occupies
 * at most one line item; re-adding an existing book increments its quantity.
 */
@Service
@Transactional
public class CartService {

    private final CartRepository     cartRepository;
    private final CartItemRepository cartItemRepository;
    private final BookRepository     bookRepository;
    private final UserRepository     userRepository;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       BookRepository bookRepository,
                       UserRepository userRepository) {
        this.cartRepository     = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.bookRepository     = bookRepository;
        this.userRepository     = userRepository;
    }

    // ── View cart ─────────────────────────────────────────────────────────────

    /**
     * Returns the authenticated user's cart (empty cart if none exists).
     */
    @Transactional(readOnly = true)
    public CartResponse getCart() {
        UUID userId = SecurityUtils.getCurrentUserId();
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> emptyCartResponse(userId));
        return new CartResponse(cart);
    }

    // ── Add item ──────────────────────────────────────────────────────────────

    /**
     * Adds a book to the cart. Creates the cart if it doesn't yet exist.
     * If the book is already in the cart, its quantity is incremented.
     *
     * @throws ResourceNotFoundException if the book does not exist or is inactive
     */
    public CartResponse addItem(AddToCartRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Book book = bookRepository.findByIdAndActiveTrue(request.getBookId())
                .orElseThrow(() -> new ResourceNotFoundException("Book", "id", request.getBookId()));

        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createCart(userId));

        cartItemRepository.findByCartIdAndBookId(cart.getId(), book.getId())
                .ifPresentOrElse(
                        existing -> existing.setQuantity(existing.getQuantity() + request.getQuantity()),
                        () -> {
                            CartItem item = new CartItem();
                            item.setCart(cart);
                            item.setBook(book);
                            item.setQuantity(request.getQuantity());
                            CartItem saved = cartItemRepository.save(item);
                            // Keep the in-memory list consistent so the response
                            // reflects the new item without an extra round-trip.
                            if (!cart.getItems().contains(saved)) {
                                cart.getItems().add(saved);
                            }
                        });

        return new CartResponse(cart);
    }

    // ── Update item ───────────────────────────────────────────────────────────

    /**
     * Updates the quantity of an existing cart item.
     *
     * @throws ResourceNotFoundException if the item does not exist in the user's cart
     */
    public CartResponse updateItem(UUID itemId, UpdateCartItemRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Cart cart = getCartOrThrow(userId);
        CartItem item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", "id", itemId));
        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);
        return new CartResponse(cartRepository.findByUserId(userId).orElseThrow());
    }

    // ── Remove item ───────────────────────────────────────────────────────────

    /**
     * Removes a single item from the cart.
     *
     * @throws ResourceNotFoundException if the item does not exist in the user's cart
     */
    public CartResponse removeItem(UUID itemId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        Cart cart = getCartOrThrow(userId);
        CartItem item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", "id", itemId));
        cartItemRepository.delete(item);
        return new CartResponse(cartRepository.findByUserId(userId).orElseThrow());
    }

    // ── Clear cart ────────────────────────────────────────────────────────────

    /** Removes all items from the cart. The empty cart record is kept. */
    public void clearCart() {
        UUID userId = SecurityUtils.getCurrentUserId();
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }

    // ── Package-level helper (used by OrderService) ───────────────────────────

    /**
     * Returns the user's cart for use during order placement.
     *
     * @throws ResourceNotFoundException if no cart exists
     */
    @Transactional(readOnly = true)
    public Cart getCartForOrder(UUID userId) {
        return cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for user"));
    }

    /**
     * Clears all items from the cart after a successful order placement.
     * Called within the order transaction.
     */
    public void clearCartForUser(UUID userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private Cart createCart(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        Cart cart = new Cart();
        cart.setUser(user);
        return cartRepository.save(cart);
    }

    private Cart getCartOrThrow(UUID userId) {
        return cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for user"));
    }

    /** Returns a transient empty Cart for display purposes (never persisted). */
    private Cart emptyCartResponse(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        Cart cart = new Cart();
        cart.setUser(user);
        return cart;
    }
}
