package com.ebookstore.auth.dto;

/**
 * Response body for {@code POST /api/auth/login} and {@code POST /api/auth/refresh}.
 *
 * <p>The refresh token is included in the login response body.
 * On a refresh call, only {@code accessToken} and {@code expiresIn} are populated;
 * {@code refreshToken} is null (use {@link com.fasterxml.jackson.annotation.JsonInclude}
 * on the field if you want to omit nulls — handled globally by JacksonConfig).
 */
public class TokenResponse {

    private final String accessToken;
    private final String refreshToken;
    private final long expiresIn;
    private final String tokenType = "Bearer";

    public TokenResponse(String accessToken, String refreshToken, long expiresIn) {
        this.accessToken  = accessToken;
        this.refreshToken = refreshToken;
        this.expiresIn    = expiresIn;
    }

    public String getAccessToken()  { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public long getExpiresIn()      { return expiresIn; }
    public String getTokenType()    { return tokenType; }
}
