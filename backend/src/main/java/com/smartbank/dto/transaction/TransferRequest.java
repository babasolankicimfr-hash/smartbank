package com.smartbank.dto.transaction;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TransferRequest(
        @NotBlank(message = "Beneficiary account number is required")
        String beneficiaryAccountNumber,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Minimum transfer amount is 1.00")
        @DecimalMax(value = "200000.00", message = "Maximum single transfer is 200,000.00")
        BigDecimal amount,

        @NotBlank(message = "Transaction PIN is required")
        @Pattern(regexp = "^[0-9]{4}$", message = "PIN must be 4 digits")
        String pin,

        @Size(max = 200)
        String remarks,

        String idempotencyKey
) {}
