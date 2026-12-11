package com.smartbank.dto.auth;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        String role,
        String customerId,
        String fullName,
        String email,
        String primaryAccountNumber,
        boolean pinSet
) {}
