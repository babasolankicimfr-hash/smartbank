package com.smartbank.dto.admin;

import com.smartbank.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateAccountStatusRequest(
        @NotNull(message = "Account status is required")
        AccountStatus status,
        String reason
) {}
