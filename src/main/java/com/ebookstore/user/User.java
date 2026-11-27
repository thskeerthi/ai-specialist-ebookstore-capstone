package com.ebookstore.user;

import jakarta.persistence.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * JPA entity for the {@code users} table.
 *
 * <p>Implements {@link UserDetails} so it can be used directly by Spring Security
 * without an additional adapter class.
 */
@Entity
@Table(name = "users")
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Role role = Role.CUSTOMER;

    @Column(name = "gift_points_balance", nullable = false)
    private int giftPointsBalance = 0;

    @Column(nullable = false)
    private boolean enabled = true;

    /**
     * Optimistic-lock version column — prevents lost-update on gift_points_balance.
     */
    @Version
    @Column(nullable = false)
    private long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ── Lifecycle hooks ───────────────────────────────────────────────────────

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    // ── UserDetails ───────────────────────────────────────────────────────────

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    /** Returns the BCrypt-hashed password stored in the database. */
    @Override
    public String getPassword() {
        return passwordHash;
    }

    /** Returns the user's email address, which serves as the login username. */
    @Override
    public String getUsername() {
        return email;
    }

    @Override public boolean isAccountNonExpired()  { return true; }
    @Override public boolean isAccountNonLocked()   { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled()             { return enabled; }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                     { return id; }
    public String getEmail()                { return email; }
    public void setEmail(String email)      { this.email = email; }
    public String getPasswordHash()         { return passwordHash; }
    public void setPasswordHash(String h)   { this.passwordHash = h; }
    public String getFullName()             { return fullName; }
    public void setFullName(String n)       { this.fullName = n; }
    public Role getRole()                   { return role; }
    public void setRole(Role role)          { this.role = role; }
    public int getGiftPointsBalance()       { return giftPointsBalance; }
    public void setGiftPointsBalance(int b) { this.giftPointsBalance = b; }
    public void setEnabled(boolean e)       { this.enabled = e; }
    public long getVersion()                { return version; }
    public Instant getCreatedAt()           { return createdAt; }
    public Instant getUpdatedAt()           { return updatedAt; }

    // ── Role enum ─────────────────────────────────────────────────────────────

    public enum Role { CUSTOMER, ADMIN }
}
