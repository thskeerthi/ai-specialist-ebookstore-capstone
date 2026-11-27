package com.ebookstore.inventory;

import com.ebookstore.catalog.book.Book;
import com.ebookstore.common.exception.InsufficientStockException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link InventoryService}.
 */
@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock private InventoryRepository inventoryRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private UUID      bookId;
    private Inventory inventory;

    @BeforeEach
    void setUp() {
        bookId    = UUID.randomUUID();
        inventory = buildInventory(bookId, 10);
    }

    // ── getQuantity ───────────────────────────────────────────────────────────

    @Test
    void getQuantity_existingBook_returnsQuantity() {
        when(inventoryRepository.findByBookId(bookId)).thenReturn(Optional.of(inventory));

        assertThat(inventoryService.getQuantity(bookId)).isEqualTo(10);
    }

    @Test
    void getQuantity_notFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(inventoryRepository.findByBookId(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.getQuantity(unknownId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Inventory");
    }

    // ── setQuantity ───────────────────────────────────────────────────────────

    @Test
    void setQuantity_valid_updatesAndReturns() {
        when(inventoryRepository.findByBookId(bookId)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        int result = inventoryService.setQuantity(bookId, 25);

        assertThat(result).isEqualTo(25);
        assertThat(inventory.getQuantity()).isEqualTo(25);
    }

    @Test
    void setQuantity_zero_allowed() {
        when(inventoryRepository.findByBookId(bookId)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        int result = inventoryService.setQuantity(bookId, 0);

        assertThat(result).isEqualTo(0);
    }

    @Test
    void setQuantity_negative_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> inventoryService.setQuantity(bookId, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("negative");
    }

    @Test
    void setQuantity_bookNotFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(inventoryRepository.findByBookId(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.setQuantity(unknownId, 5))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Inventory");
    }

    // ── decrementStock ────────────────────────────────────────────────────────

    @Test
    void decrementStock_sufficientStock_decrementsCorrectly() {
        when(inventoryRepository.findByBookId(bookId)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        inventoryService.decrementStock(bookId, "Clean Code", 3);

        assertThat(inventory.getQuantity()).isEqualTo(7);
    }

    @Test
    void decrementStock_exactStock_setsToZero() {
        when(inventoryRepository.findByBookId(bookId)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        inventoryService.decrementStock(bookId, "Clean Code", 10);

        assertThat(inventory.getQuantity()).isEqualTo(0);
    }

    @Test
    void decrementStock_insufficientStock_throwsInsufficientStockException() {
        when(inventoryRepository.findByBookId(bookId)).thenReturn(Optional.of(inventory));

        assertThatThrownBy(() -> inventoryService.decrementStock(bookId, "Clean Code", 11))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Clean Code");
    }

    @Test
    void decrementStock_notFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(inventoryRepository.findByBookId(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.decrementStock(unknownId, "Title", 1))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── restoreStock ──────────────────────────────────────────────────────────

    @Test
    void restoreStock_addsToExistingQuantity() {
        when(inventoryRepository.findByBookId(bookId)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        inventoryService.restoreStock(bookId, 5);

        assertThat(inventory.getQuantity()).isEqualTo(15);
    }

    @Test
    void restoreStock_notFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(inventoryRepository.findByBookId(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.restoreStock(unknownId, 5))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private Inventory buildInventory(UUID bookId, int quantity) {
        Inventory inv = new Inventory();
        ReflectionTestUtils.setField(inv, "id", UUID.randomUUID());
        // We use a stub Book just to satisfy the relationship
        Book book = new Book();
        ReflectionTestUtils.setField(book, "id", bookId);
        inv.setBook(book);
        inv.setQuantity(quantity);
        return inv;
    }
}
