package com.ebookstore.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * Request body for updating the authenticated user's profile.
 * All fields are optional — only non-null fields are applied.
 */
@Schema(description = "Update profile — provide only the fields to change")
public class UpdateProfileRequest {

    @Size(max = 255, message = "Full name must not exceed 255 characters")
    @Schema(description = "New full name", nullable = true)
    private String fullName;

    @Size(min = 8, max = 255, message = "Password must be 8–255 characters")
    @Schema(description = "New password (plain-text — will be hashed)", nullable = true)
    private String password;

    public String getFullName()             { return fullName; }
    public void setFullName(String n)       { this.fullName = n; }
    public String getPassword()             { return password; }
    public void setPassword(String p)       { this.password = p; }
}
