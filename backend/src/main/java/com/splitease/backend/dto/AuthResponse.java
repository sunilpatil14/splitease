package com.splitease.backend.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserResponse user
) {}
