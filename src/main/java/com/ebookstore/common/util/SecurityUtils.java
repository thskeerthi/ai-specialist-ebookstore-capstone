package com.ebookstore.common.util;

import com.ebookstore.common.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.UUID;

/**
 * Utility methods for extracting the authenticated principal from
 * {@link SecurityContextHolder}.
 *
 * <p>All methods are static so they can be called from service-layer code
 * without injecting a Spring bean.
 */
public final class SecurityUtils {

    private SecurityUtils() {}

    /**
     * Returns the email (username) of the currently authenticated user.
     *
     * @throws ResourceNotFoundException if there is no authenticated principal
     */
    public static String getCurrentUserEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResourceNotFoundException("No authenticated user in security context");
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof UserDetails ud) {
            return ud.getUsername();
        }
        return principal.toString();
    }

    /**
     * Returns the UUID extracted from the authenticated principal's name.
     * The principal name is set to the user's UUID string in
     * {@link com.ebookstore.auth.JwtAuthenticationFilter}.
     *
     * @throws ResourceNotFoundException if there is no authenticated principal
     */
    public static UUID getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResourceNotFoundException("No authenticated user in security context");
        }
        return UUID.fromString(auth.getName());
    }
}
