package com.smartbank.dto.auth;

import com.smartbank.enums.AccountType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email address is required")
        String email,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^[0-9]{10,15}$", message = "Phone number must be 10 to 15 digits")
        String phone,

        @NotBlank(message = "Address is required")
        @Size(max = 255, message = "Address cannot exceed 255 characters")
        String address,

        LocalDate dateOfBirth,

        @Pattern(regexp = "^$|^[A-Z]{5}[0-9]{4}[A-Z]$", message = "Invalid PAN format (e.g. ABCDE1234F)")
        String panNumber,

        @NotNull(message = "Account type is required")
        AccountType accountType,

        @DecimalMin(value = "0.00", message = "Initial deposit cannot be negative")
        @DecimalMax(value = "500000.00", message = "Initial deposit cannot exceed 500,000")
        BigDecimal initialDeposit,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be at least 8 characters")
        String password,

        @Pattern(regexp = "^$|^[0-9]{4}$", message = "ATM PIN must be exactly 4 digits")
        String atmPin
) {}
