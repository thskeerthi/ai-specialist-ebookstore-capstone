package com.ebookstore.user.dto;

import com.ebookstore.user.UserAddress;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

/**
 * Read-only projection of a {@link UserAddress}.
 */
@Schema(description = "User address details")
public class AddressResponse {

    private final UUID                     id;
    private final UserAddress.AddressType  addressType;
    private final String                   fullName;
    private final String                   phone;
    private final String                   addressLine1;
    private final String                   addressLine2;
    private final String                   city;
    private final String                   stateProvince;
    private final String                   postalCode;
    private final String                   country;
    private final boolean                  isDefault;
    private final Instant                  createdAt;
    private final Instant                  updatedAt;

    public AddressResponse(UserAddress address) {
        this.id            = address.getId();
        this.addressType   = address.getAddressType();
        this.fullName      = address.getFullName();
        this.phone         = address.getPhone();
        this.addressLine1  = address.getAddressLine1();
        this.addressLine2  = address.getAddressLine2();
        this.city          = address.getCity();
        this.stateProvince = address.getStateProvince();
        this.postalCode    = address.getPostalCode();
        this.country       = address.getCountry();
        this.isDefault     = address.isDefault();
        this.createdAt     = address.getCreatedAt();
        this.updatedAt     = address.getUpdatedAt();
    }

    public UUID                    getId()            { return id; }
    public UserAddress.AddressType getAddressType()   { return addressType; }
    public String                  getFullName()      { return fullName; }
    public String                  getPhone()         { return phone; }
    public String                  getAddressLine1()  { return addressLine1; }
    public String                  getAddressLine2()  { return addressLine2; }
    public String                  getCity()          { return city; }
    public String                  getStateProvince() { return stateProvince; }
    public String                  getPostalCode()    { return postalCode; }
    public String                  getCountry()       { return country; }
    public boolean                 isDefault()        { return isDefault; }
    public Instant                 getCreatedAt()     { return createdAt; }
    public Instant                 getUpdatedAt()     { return updatedAt; }
}
