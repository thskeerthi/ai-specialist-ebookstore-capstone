package com.ebookstore.auth;

import com.ebookstore.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code refresh_tokens} table.
 *
 * <p>The raw refresh token is <strong>never</strong> stored. Only the
 * SHA-256 hex digest is persisted in {@code token_hash}.
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** SHA-256 hex digest of the raw token value. */
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean revoked = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                     { return id; }
    public User getUser()                   { return user; }
    public void setUser(User user)          { this.user = user; }
    public String getTokenHash()            { return tokenHash; }
    public void setTokenHash(String h)      { this.tokenHash = h; }
    public Instant getExpiresAt()           { return expiresAt; }
    public void setExpiresAt(Instant e)     { this.expiresAt = e; }
    public boolean isRevoked()              { return revoked; }
    public void setRevoked(boolean revoked) { this.revoked = revoked; }
    public Instant getCreatedAt()           { return createdAt; }
}
