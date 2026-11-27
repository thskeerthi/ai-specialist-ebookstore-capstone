package com.ebookstore.user.dto;

import com.ebookstore.user.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

/**
 * Read-only projection of a {@link User} returned to the authenticated customer.
 */
@Schema(description = "Authenticated user's profile")
public class UserProfileResponse {

    private final UUID    id;
    private final String  email;
    private final String  fullName;
    private final String  role;
    private final int     giftPointsBalance;
    private final boolean enabled;
    private final Instant createdAt;
    private final Instant updatedAt;

    public UserProfileResponse(User user) {
        this.id                = user.getId();
        this.email             = user.getEmail();
        this.fullName          = user.getFullName();
        this.role              = user.getRole().name();
        this.giftPointsBalance = user.getGiftPointsBalance();
        this.enabled           = user.isEnabled();
        this.createdAt         = user.getCreatedAt();
        this.updatedAt         = user.getUpdatedAt();
    }

    public UUID    getId()                 { return id; }
    public String  getEmail()              { return email; }
    public String  getFullName()           { return fullName; }
    public String  getRole()               { return role; }
    public int     getGiftPointsBalance()  { return giftPointsBalance; }
    public boolean isEnabled()             { return enabled; }
    public Instant getCreatedAt()          { return createdAt; }
    public Instant getUpdatedAt()          { return updatedAt; }
}
