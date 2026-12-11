package com.smartbank.dto.atm;

import java.math.BigDecimal;

public record AtmAuthResponse(
        String atmToken,
        String cardHolderName,
        String maskedCardNumber,
        String maskedAccountNumber,
        String accountType,
        BigDecimal balance,
        BigDecimal dailyWithdrawalLimit,
        BigDecimal todayWithdrawn
) {}
