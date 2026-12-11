package com.smartbank.dto.auth;

public record ForgotPasswordResponse(
        String message,
        String simulationResetToken
) {}
