package com.smartbank.dto.admin;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminTransactionDto(
        Long id,
        String transactionRef,
        String accountNumber,
        String customerName,
        String transactionType,
        String direction,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String counterpartyAccountNumber,
        String channel,
        String status,
        boolean flaggedSuspicious,
        String remarks,
        LocalDateTime createdAt
) {}
