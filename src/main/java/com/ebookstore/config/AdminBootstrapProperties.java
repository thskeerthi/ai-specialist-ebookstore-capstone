package com.ebookstore.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for the admin bootstrap mechanism.
 *
 * <p>Both values are <strong>required</strong>; the application refuses to start
 * if either is missing or blank (enforced by {@link AdminBootstrapService}).
 *
 * <p>Bind via environment variables:
 * <pre>
 *   ADMIN_EMAIL=admin@example.com
 *   ADMIN_PASSWORD=&lt;strong-password&gt;
 * </pre>
 *
 * @see AdminBootstrapService
 */
@ConfigurationProperties(prefix = "app.admin")
public class AdminBootstrapProperties {

    /** Administrator email address. Maps to env var {@code ADMIN_EMAIL}. */
    private String email;

    /**
     * Administrator plaintext password — stored only as a BCrypt hash;
     * cleared from memory immediately after hashing.
     * Maps to env var {@code ADMIN_PASSWORD}.
     */
    private String password;

    public String getEmail()              { return email; }
    public void   setEmail(String email)  { this.email = email; }
    public String getPassword()           { return password; }
    public void   setPassword(String pw)  { this.password = pw; }
}
