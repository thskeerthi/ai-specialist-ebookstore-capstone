package com.ebookstore.user;

import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.user.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Business logic for user profile and address management.
 */
@Service
@Transactional
public class UserService {

    private final UserRepository        userRepository;
    private final UserAddressRepository addressRepository;
    private final PasswordEncoder       passwordEncoder;

    public UserService(UserRepository userRepository,
                       UserAddressRepository addressRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository    = userRepository;
        this.addressRepository = addressRepository;
        this.passwordEncoder   = passwordEncoder;
    }

    // ── Admin user queries ────────────────────────────────────────────────────

    /** Returns a paginated list of all users (admin use). */
    @Transactional(readOnly = true)
    public Page<UserProfileResponse> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(UserProfileResponse::new);
    }

    /** Returns a single user by ID (admin use). */
    @Transactional(readOnly = true)
    public UserProfileResponse getUserById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        return new UserProfileResponse(user);
    }

    // ── Profile ───────────────────────────────────────────────────────────────

    /** Returns the authenticated user's profile. */
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile() {
        return new UserProfileResponse(currentUser());
    }

    /**
     * Updates full name and/or password for the authenticated user.
     * Only non-null fields in the request are applied.
     */
    public UserProfileResponse updateProfile(UpdateProfileRequest request) {
        User user = currentUser();
        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().strip());
        }
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        return new UserProfileResponse(userRepository.save(user));
    }

    // ── Addresses ─────────────────────────────────────────────────────────────

    /** Lists all addresses for the authenticated user. */
    @Transactional(readOnly = true)
    public List<AddressResponse> listAddresses() {
        UUID userId = SecurityUtils.getCurrentUserId();
        return addressRepository.findByUserId(userId).stream()
                .map(AddressResponse::new)
                .toList();
    }

    /** Adds a new address for the authenticated user. */
    public AddressResponse addAddress(AddressRequest request) {
        User user = currentUser();
        UserAddress address = new UserAddress();
        address.setUser(user);
        applyAddressRequest(address, request);
        return new AddressResponse(addressRepository.save(address));
    }

    /**
     * Updates an existing address.
     *
     * @throws ResourceNotFoundException if the address does not belong to the authenticated user
     */
    public AddressResponse updateAddress(UUID addressId, AddressRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        UserAddress address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));
        applyAddressRequest(address, request);
        return new AddressResponse(addressRepository.save(address));
    }

    /**
     * Deletes an address.
     *
     * @throws ResourceNotFoundException if the address does not belong to the authenticated user
     */
    public void deleteAddress(UUID addressId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        UserAddress address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));
        addressRepository.delete(address);
    }

    /**
     * Sets an address as the user's default billing address.
     * Clears the default flag on all other addresses first.
     *
     * @throws ResourceNotFoundException if the address does not belong to the authenticated user
     */
    public AddressResponse setDefaultAddress(UUID addressId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        UserAddress address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));
        addressRepository.clearDefaultForUser(userId);
        address.setDefault(true);
        return new AddressResponse(addressRepository.save(address));
    }

    // ── Package-level helper (used by OrderService) ───────────────────────────

    /**
     * Returns the address as a JSON string snapshot for capture at order time.
     * Visible to OrderService in the same package hierarchy.
     */
    @Transactional(readOnly = true)
    public UserAddress getAddressForUser(UUID addressId, UUID userId) {
        return addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private User currentUser() {
        UUID userId = SecurityUtils.getCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }

    private void applyAddressRequest(UserAddress address, AddressRequest request) {
        address.setAddressType(request.getAddressType());
        address.setFullName(request.getFullName());
        address.setPhone(request.getPhone());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity());
        address.setStateProvince(request.getStateProvince());
        address.setPostalCode(request.getPostalCode());
        address.setCountry(request.getCountry());
    }
}
