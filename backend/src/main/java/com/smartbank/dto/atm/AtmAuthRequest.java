package com.smartbank.dto.atm;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AtmAuthRequest(
        @NotBlank(message = "Card number or account number is required")
        String cardOrAccountNumber,

        @NotBlank(message = "ATM PIN is required")
        @Pattern(regexp = "^[0-9]{4}$", message = "PIN must be 4 digits")
        String pin
) {}
