package com.smartbank.dto.atm;

import java.time.LocalDateTime;

public record CardStatusDto(
        String maskedCardNumber,
        String cardNumber,
        String cardHolderName,
        String expiryDate,
        boolean pinSet,
        String cardStatus,
        int failedPinAttempts,
        LocalDateTime pinLockedUntil
) {}
