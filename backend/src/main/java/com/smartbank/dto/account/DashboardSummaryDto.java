package com.smartbank.dto.account;

import com.smartbank.dto.transaction.TransactionDto;
import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryDto(
        ProfileDto profile,
        AccountSummaryDto account,
        BigDecimal monthlyIncome,
        BigDecimal monthlySpending,
        long unreadNotifications,
        List<TransactionDto> recentTransactions,
        List<MonthlyAnalyticsPoint> analytics
) {}
