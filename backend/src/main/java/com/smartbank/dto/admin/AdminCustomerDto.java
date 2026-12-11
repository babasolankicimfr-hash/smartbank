package com.smartbank.dto.admin;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminCustomerDto(
        Long customerDbId,
        String customerId,
        String fullName,
        String email,
        String phone,
        String address,
        String kycStatus,
        Long accountId,
        String accountNumber,
        String accountType,
        BigDecimal balance,
        String accountStatus,
        boolean userEnabled,
        LocalDateTime createdAt
) {}
