package com.smartbank.dto.account;

import java.math.BigDecimal;

public record MonthlyAnalyticsPoint(
        String month,
        BigDecimal income,
        BigDecimal expense
) {}
