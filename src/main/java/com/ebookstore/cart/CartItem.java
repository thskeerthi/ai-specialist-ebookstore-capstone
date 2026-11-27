package com.ebookstore.cart;

import com.ebookstore.catalog.book.Book;
import jakarta.persistence.*;

import java.util.UUID;

/**
 * JPA entity for the {@code cart_items} table.
 *
 * <p>One item per book per cart (UNIQUE on {@code cart_id, book_id}).
 */
@Entity
@Table(name = "cart_items")
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false)
    private int quantity;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                     { return id; }
    public Cart getCart()                   { return cart; }
    public void setCart(Cart cart)          { this.cart = cart; }
    public Book getBook()                   { return book; }
    public void setBook(Book book)          { this.book = book; }
    public int getQuantity()                { return quantity; }
    public void setQuantity(int quantity)   { this.quantity = quantity; }
}
