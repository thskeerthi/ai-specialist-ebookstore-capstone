package com.ebookstore.inventory;

import com.ebookstore.common.exception.InsufficientStockException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Business logic for inventory management.
 *
 * <p>Handles stock quantity queries and mutations. All write operations
 * are called transactionally from {@code OrderService} and
 * {@code CancellationService} (future phases). Admin can also set stock
 * directly via the Admin API.
 */
@Service
@Transactional
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    public InventoryService(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    // ── Read operations ───────────────────────────────────────────────────────

    /**
     * Returns the current stock quantity for the given book.
     *
     * @throws ResourceNotFoundException if no inventory record exists for the book
     */
    @Transactional(readOnly = true)
    public int getQuantity(UUID bookId) {
        return findByBookId(bookId).getQuantity();
    }

    // ── Admin write operations ────────────────────────────────────────────────

    /**
     * Sets the stock quantity for a book (admin operation).
     * Creates the inventory record if one does not yet exist.
     *
     * @param bookId   the book's UUID
     * @param quantity new stock quantity (must be ≥ 0)
     * @throws IllegalArgumentException if quantity is negative
     */
    public int setQuantity(UUID bookId, int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity must not be negative");
        }
        Inventory inv = inventoryRepository.findByBookId(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", "bookId", bookId));
        inv.setQuantity(quantity);
        return inventoryRepository.save(inv).getQuantity();
    }

    // ── Order-flow operations (called by OrderService) ────────────────────────

    /**
     * Decrements stock by the given amount.
     * Used during order placement (§6.1 step 11).
     *
     * @throws InsufficientStockException if available stock is less than requested
     * @throws ResourceNotFoundException  if no inventory record exists for the book
     */
    public void decrementStock(UUID bookId, String bookTitle, int amount) {
        Inventory inv = findByBookId(bookId);
        if (inv.getQuantity() < amount) {
            throw new InsufficientStockException(bookTitle, amount, inv.getQuantity());
        }
        inv.setQuantity(inv.getQuantity() - amount);
        inventoryRepository.save(inv);
    }

    /**
     * Restores stock by the given amount.
     * Used during order cancellation (§6.3).
     *
     * @throws ResourceNotFoundException if no inventory record exists for the book
     */
    public void restoreStock(UUID bookId, int amount) {
        Inventory inv = findByBookId(bookId);
        inv.setQuantity(inv.getQuantity() + amount);
        inventoryRepository.save(inv);
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private Inventory findByBookId(UUID bookId) {
        return inventoryRepository.findByBookId(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", "bookId", bookId));
    }
}
