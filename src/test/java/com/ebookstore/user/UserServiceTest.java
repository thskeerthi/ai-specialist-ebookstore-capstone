package com.ebookstore.user;

import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.user.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UserService}.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository        userRepository;
    @Mock private UserAddressRepository addressRepository;

    private PasswordEncoder passwordEncoder;
    private UserService     userService;

    private UUID userId;
    private User user;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        userService = new UserService(userRepository, addressRepository, passwordEncoder);
        userId = UUID.randomUUID();
        user   = buildUser(userId, "alice@example.com", "Alice");
    }

    // ── getProfile ────────────────────────────────────────────────────────────

    @Test
    void getProfile_returnsProfile() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            UserProfileResponse profile = userService.getProfile();

            assertThat(profile.getEmail()).isEqualTo("alice@example.com");
            assertThat(profile.getFullName()).isEqualTo("Alice");
        }
    }

    // ── updateProfile ─────────────────────────────────────────────────────────

    @Test
    void updateProfile_updatesFullName() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateProfileRequest req = new UpdateProfileRequest();
            req.setFullName("Alice Updated");
            UserProfileResponse result = userService.updateProfile(req);

            assertThat(result.getFullName()).isEqualTo("Alice Updated");
        }
    }

    @Test
    void updateProfile_updatesPassword_encodesIt() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateProfileRequest req = new UpdateProfileRequest();
            req.setPassword("NewPassword1!");
            userService.updateProfile(req);

            assertThat(user.getPasswordHash()).isNotEqualTo("NewPassword1!");
            assertThat(passwordEncoder.matches("NewPassword1!", user.getPasswordHash())).isTrue();
        }
    }

    // ── listAddresses ─────────────────────────────────────────────────────────

    @Test
    void listAddresses_returnsAll() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            UserAddress addr = buildAddress(user);
            when(addressRepository.findByUserId(userId)).thenReturn(List.of(addr));

            List<AddressResponse> result = userService.listAddresses();
            assertThat(result).hasSize(1);
        }
    }

    // ── addAddress ────────────────────────────────────────────────────────────

    @Test
    void addAddress_savesAndReturnsResponse() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(addressRepository.save(any())).thenAnswer(inv -> {
                UserAddress a = inv.getArgument(0);
                ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
                return a;
            });

            AddressRequest req = buildAddressRequest();
            AddressResponse result = userService.addAddress(req);

            assertThat(result.getCity()).isEqualTo("Springfield");
        }
    }

    // ── updateAddress ─────────────────────────────────────────────────────────

    @Test
    void updateAddress_notFound_throwsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(addressRepository.findByIdAndUserId(any(), eq(userId))).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.updateAddress(UUID.randomUUID(), buildAddressRequest()))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ── setDefaultAddress ─────────────────────────────────────────────────────

    @Test
    void setDefaultAddress_clearsOtherDefaultsAndSetsNew() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            UserAddress addr = buildAddress(user);
            when(addressRepository.findByIdAndUserId(addr.getId(), userId)).thenReturn(Optional.of(addr));
            when(addressRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            AddressResponse result = userService.setDefaultAddress(addr.getId());

            verify(addressRepository).clearDefaultForUser(userId);
            assertThat(result.isDefault()).isTrue();
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private User buildUser(UUID id, String email, String name) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail(email);
        u.setFullName(name);
        u.setPasswordHash(passwordEncoder.encode("Password1!"));
        u.setRole(User.Role.CUSTOMER);
        return u;
    }

    private UserAddress buildAddress(User owner) {
        UserAddress a = new UserAddress();
        ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
        a.setUser(owner);
        a.setAddressType(UserAddress.AddressType.BILLING);
        a.setFullName("Alice");
        a.setAddressLine1("123 Main St");
        a.setCity("Springfield");
        a.setPostalCode("12345");
        a.setCountry("USA");
        return a;
    }

    private AddressRequest buildAddressRequest() {
        AddressRequest r = new AddressRequest();
        r.setAddressType(UserAddress.AddressType.BILLING);
        r.setFullName("Alice");
        r.setAddressLine1("123 Main St");
        r.setCity("Springfield");
        r.setPostalCode("12345");
        r.setCountry("USA");
        return r;
    }
}
