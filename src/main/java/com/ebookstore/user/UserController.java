package com.ebookstore.user;

import com.ebookstore.user.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * User profile and address management endpoints.
 * All endpoints require a valid Bearer token (CUSTOMER or ADMIN role).
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "User profile and address management")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // ── Profile ───────────────────────────────────────────────────────────────

    @GetMapping("/me")
    @Operation(summary = "Get authenticated user's profile and gift points balance")
    public ResponseEntity<UserProfileResponse> getProfile() {
        return ResponseEntity.ok(userService.getProfile());
    }

    @PutMapping("/me")
    @Operation(summary = "Update full name or password")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userService.updateProfile(request));
    }

    // ── Addresses ─────────────────────────────────────────────────────────────

    @GetMapping("/me/addresses")
    @Operation(summary = "List all addresses for the authenticated user")
    public ResponseEntity<List<AddressResponse>> listAddresses() {
        return ResponseEntity.ok(userService.listAddresses());
    }

    @PostMapping("/me/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a new address")
    public ResponseEntity<AddressResponse> addAddress(
            @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.addAddress(request));
    }

    @PutMapping("/me/addresses/{id}")
    @Operation(summary = "Update an existing address")
    public ResponseEntity<AddressResponse> updateAddress(
            @Parameter(description = "Address UUID") @PathVariable UUID id,
            @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(userService.updateAddress(id, request));
    }

    @DeleteMapping("/me/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an address")
    public ResponseEntity<Void> deleteAddress(
            @Parameter(description = "Address UUID") @PathVariable UUID id) {
        userService.deleteAddress(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/me/addresses/{id}/default")
    @Operation(summary = "Set address as the default billing address")
    public ResponseEntity<AddressResponse> setDefaultAddress(
            @Parameter(description = "Address UUID") @PathVariable UUID id) {
        return ResponseEntity.ok(userService.setDefaultAddress(id));
    }
}
