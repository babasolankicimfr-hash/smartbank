package com.smartbank.dto.account;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountSummaryDto(
        Long accountId,
        String accountNumber,
        String maskedAccountNumber,
        String accountType,
        BigDecimal balance,
        String currency,
        String status,
        BigDecimal dailyWithdrawalLimit,
        BigDecimal dailyTransferLimit,
        BigDecimal todayWithdrawn,
        BigDecimal todayTransferred,
        String ifscCode,
        String branchName,
        String maskedCardNumber,
        boolean pinSet,
        String cardStatus,
        LocalDateTime createdAt
) {}
