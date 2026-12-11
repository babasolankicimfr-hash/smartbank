package com.smartbank.dto.atm;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SetPinRequest(
        @NotBlank(message = "Account password is required to set initial PIN")
        String password,

        @NotBlank(message = "New PIN is required")
        @Pattern(regexp = "^[0-9]{4}$", message = "PIN must be exactly 4 digits")
        String newPin
) {}
