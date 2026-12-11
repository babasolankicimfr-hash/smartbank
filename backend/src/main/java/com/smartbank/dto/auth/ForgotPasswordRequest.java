package com.smartbank.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordRequest(
        @NotBlank(message = "Email, Customer ID, or Account number is required")
        String identifier
) {}
