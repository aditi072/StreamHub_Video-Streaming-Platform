package com.streamhub.auth.dto;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthResponse {

    private String accessToken;

    @Builder.Default
    private String tokenType = "Bearer";

    private long expiresInSeconds;

    private String refreshToken;

    private long refreshExpiresInSeconds;
}
