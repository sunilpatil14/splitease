package com.splitease.backend.dto;

public record UserResponse(
        Long id,
        String fullName,
        String email
) {}
