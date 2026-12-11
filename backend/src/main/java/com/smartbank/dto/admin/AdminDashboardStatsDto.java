package com.smartbank.dto.admin;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record AdminDashboardStatsDto(
        long totalCustomers,
        long totalAccounts,
        long totalTransactions,
        long suspiciousTransactionsCount,
        BigDecimal totalBankDeposits,
        Map<String, Long> transactionTypeBreakdown,
        List<AdminTransactionDto> recentSuspiciousTransactions
) {}
