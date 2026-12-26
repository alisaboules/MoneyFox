package com.moneyfox.expense;

import java.math.BigDecimal;
import java.util.Map;

public record ExpenseStatistics(
    BigDecimal totalAmount,
    int expenseCount,
    Map<ExpenseCategory, BigDecimal> amountsByCategory,
    Map<ExpenseCategory, BigDecimal> percentagesByCategory) {}
