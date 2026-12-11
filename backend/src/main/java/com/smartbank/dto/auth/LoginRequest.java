package com.smartbank.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Account number, Customer ID, or Email is required")
        String identifier,

        @NotBlank(message = "Password is required")
        String password
) {}
