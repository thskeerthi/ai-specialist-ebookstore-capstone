package com.ebookstore.library;

import com.ebookstore.catalog.book.Book;
import com.ebookstore.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code ebook_access} table.
 *
 * <p>One row is created per book per order after payment succeeds.
 * Access is revoked ({@code revoked = true}) on order cancellation.
 */
@Entity
@Table(name = "ebook_access")
public class EbookAccess {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "download_url", nullable = false, columnDefinition = "TEXT")
    private String downloadUrl;

    @Column(name = "download_count", nullable = false)
    private int downloadCount = 0;

    @Column(name = "max_downloads", nullable = false)
    private int maxDownloads = 5;

    @Column(name = "access_expires_at")
    private Instant accessExpiresAt;

    @Column(name = "granted_at", nullable = false, updatable = false)
    private Instant grantedAt;

    @Column(nullable = false)
    private boolean revoked = false;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @PrePersist
    void prePersist() { grantedAt = Instant.now(); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID    getId()                             { return id; }
    public User    getUser()                           { return user; }
    public void    setUser(User user)                  { this.user = user; }
    public Book    getBook()                           { return book; }
    public void    setBook(Book book)                  { this.book = book; }
    public UUID    getOrderId()                        { return orderId; }
    public void    setOrderId(UUID orderId)            { this.orderId = orderId; }
    public String  getDownloadUrl()                    { return downloadUrl; }
    public void    setDownloadUrl(String url)          { this.downloadUrl = url; }
    public int     getDownloadCount()                  { return downloadCount; }
    public void    setDownloadCount(int count)         { this.downloadCount = count; }
    public int     getMaxDownloads()                   { return maxDownloads; }
    public void    setMaxDownloads(int max)            { this.maxDownloads = max; }
    public Instant getAccessExpiresAt()                { return accessExpiresAt; }
    public void    setAccessExpiresAt(Instant e)       { this.accessExpiresAt = e; }
    public Instant getGrantedAt()                      { return grantedAt; }
    public boolean isRevoked()                         { return revoked; }
    public void    setRevoked(boolean revoked)         { this.revoked = revoked; }
    public Instant getRevokedAt()                      { return revokedAt; }
    public void    setRevokedAt(Instant t)             { this.revokedAt = t; }
}
