package com.ramiaka.grooming.auth.controller.dto.auth;

import java.time.Instant;

public record TokenResponse(
        String accessToken,
        Instant accessTokenExpiresAt,
        String refreshToken,
        Instant refreshTokenExpiresAt,
        String tokenType) {

    public static TokenResponse of(
            String accessToken, Instant accessExpiresAt, String refreshToken, Instant refreshExpiresAt) {
        return new TokenResponse(accessToken, accessExpiresAt, refreshToken, refreshExpiresAt, "Bearer");
    }
}
