package com.ebookstore.user.dto;

import com.ebookstore.user.UserAddress;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating or updating a user address.
 */
@Schema(description = "Create or update an address")
public class AddressRequest {

    @NotNull(message = "Address type is required (BILLING or CONTACT)")
    @Schema(description = "Address type", example = "BILLING")
    private UserAddress.AddressType addressType;

    @NotBlank(message = "Full name is required")
    @Size(max = 255)
    @Schema(description = "Full name on address")
    private String fullName;

    @Size(max = 30)
    @Schema(description = "Phone number", nullable = true)
    private String phone;

    @NotBlank(message = "Address line 1 is required")
    @Size(max = 255)
    @Schema(description = "Street address line 1")
    private String addressLine1;

    @Size(max = 255)
    @Schema(description = "Street address line 2", nullable = true)
    private String addressLine2;

    @NotBlank(message = "City is required")
    @Size(max = 100)
    @Schema(description = "City")
    private String city;

    @Size(max = 100)
    @Schema(description = "State or province", nullable = true)
    private String stateProvince;

    @NotBlank(message = "Postal code is required")
    @Size(max = 20)
    @Schema(description = "Postal / ZIP code")
    private String postalCode;

    @NotBlank(message = "Country is required")
    @Size(max = 100)
    @Schema(description = "Country")
    private String country;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UserAddress.AddressType getAddressType()          { return addressType; }
    public void setAddressType(UserAddress.AddressType t)    { this.addressType = t; }
    public String getFullName()                              { return fullName; }
    public void setFullName(String n)                        { this.fullName = n; }
    public String getPhone()                                 { return phone; }
    public void setPhone(String p)                           { this.phone = p; }
    public String getAddressLine1()                          { return addressLine1; }
    public void setAddressLine1(String a)                    { this.addressLine1 = a; }
    public String getAddressLine2()                          { return addressLine2; }
    public void setAddressLine2(String a)                    { this.addressLine2 = a; }
    public String getCity()                                  { return city; }
    public void setCity(String city)                         { this.city = city; }
    public String getStateProvince()                         { return stateProvince; }
    public void setStateProvince(String s)                   { this.stateProvince = s; }
    public String getPostalCode()                            { return postalCode; }
    public void setPostalCode(String p)                      { this.postalCode = p; }
    public String getCountry()                               { return country; }
    public void setCountry(String c)                         { this.country = c; }
}
