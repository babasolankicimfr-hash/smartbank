package com.smartbank.dto.transaction;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record DepositRequest(
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Minimum deposit amount is 1.00")
        @DecimalMax(value = "500000.00", message = "Maximum single deposit is 500,000.00")
        BigDecimal amount,

        @Size(max = 200, message = "Remarks cannot exceed 200 characters")
        String remarks,

        String idempotencyKey
) {}
