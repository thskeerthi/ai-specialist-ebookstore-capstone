package com.ebookstore.order;

import com.ebookstore.catalog.book.Book;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * JPA entity for the {@code order_items} table.
 *
 * <p>{@code unitPrice} and {@code lineTotal} are price snapshots captured at
 * order placement time — they are never changed after creation.
 */
@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal lineTotal;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID       getId()                        { return id; }
    public Order      getOrder()                     { return order; }
    public void       setOrder(Order order)          { this.order = order; }
    public Book       getBook()                      { return book; }
    public void       setBook(Book book)             { this.book = book; }
    public int        getQuantity()                  { return quantity; }
    public void       setQuantity(int quantity)      { this.quantity = quantity; }
    public BigDecimal getUnitPrice()                 { return unitPrice; }
    public void       setUnitPrice(BigDecimal p)     { this.unitPrice = p; }
    public BigDecimal getLineTotal()                 { return lineTotal; }
    public void       setLineTotal(BigDecimal t)     { this.lineTotal = t; }
}
