package com.streamhub.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Body for POST /api/v1/auth/refresh and /api/v1/auth/logout: {"refreshToken":"..."} */
public record RefreshTokenRequest(@NotBlank(message = "Refresh token is required") String refreshToken) {
}
