package com.smartbank.dto.transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionDto(
        Long id,
        String transactionRef,
        String transactionType,
        String direction,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String counterpartyAccountNumber,
        String remarks,
        String channel,
        String status,
        boolean flaggedSuspicious,
        LocalDateTime createdAt
) {}
