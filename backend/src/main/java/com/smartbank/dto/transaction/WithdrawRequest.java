package com.smartbank.dto.transaction;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record WithdrawRequest(
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Minimum withdrawal amount is 1.00")
        @DecimalMax(value = "50000.00", message = "Maximum single withdrawal is 50,000.00")
        BigDecimal amount,

        @NotBlank(message = "Transaction PIN is required")
        @Pattern(regexp = "^[0-9]{4}$", message = "PIN must be 4 digits")
        String pin,

        @Size(max = 200)
        String remarks,

        String idempotencyKey
) {}
