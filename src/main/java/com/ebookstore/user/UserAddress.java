package com.ebookstore.user;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code user_addresses} table.
 *
 * <p>Each user may have multiple addresses of type {@code BILLING} or
 * {@code CONTACT}. At most one address per user can be marked as the
 * default billing address ({@code isDefault = true}).
 */
@Entity
@Table(name = "user_addresses")
public class UserAddress {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "address_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private AddressType addressType;

    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;

    @Column(length = 30)
    private String phone;

    @Column(name = "address_line1", nullable = false, length = 255)
    private String addressLine1;

    @Column(name = "address_line2", length = 255)
    private String addressLine2;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(name = "state_province", length = 100)
    private String stateProvince;

    @Column(name = "postal_code", nullable = false, length = 20)
    private String postalCode;

    @Column(nullable = false, length = 100)
    private String country;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    void preUpdate() { updatedAt = Instant.now(); }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                              { return id; }
    public User getUser()                            { return user; }
    public void setUser(User user)                   { this.user = user; }
    public AddressType getAddressType()              { return addressType; }
    public void setAddressType(AddressType t)        { this.addressType = t; }
    public String getFullName()                      { return fullName; }
    public void setFullName(String n)                { this.fullName = n; }
    public String getPhone()                         { return phone; }
    public void setPhone(String phone)               { this.phone = phone; }
    public String getAddressLine1()                  { return addressLine1; }
    public void setAddressLine1(String a)            { this.addressLine1 = a; }
    public String getAddressLine2()                  { return addressLine2; }
    public void setAddressLine2(String a)            { this.addressLine2 = a; }
    public String getCity()                          { return city; }
    public void setCity(String city)                 { this.city = city; }
    public String getStateProvince()                 { return stateProvince; }
    public void setStateProvince(String s)           { this.stateProvince = s; }
    public String getPostalCode()                    { return postalCode; }
    public void setPostalCode(String p)              { this.postalCode = p; }
    public String getCountry()                       { return country; }
    public void setCountry(String country)           { this.country = country; }
    public boolean isDefault()                       { return isDefault; }
    public void setDefault(boolean d)                { this.isDefault = d; }
    public Instant getCreatedAt()                    { return createdAt; }
    public Instant getUpdatedAt()                    { return updatedAt; }

    public enum AddressType { BILLING, CONTACT }
}
