package com.moneyfox.expense;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class ExpenseStatisticsService {

  private final ExpenseService expenseService;

  public ExpenseStatisticsService(ExpenseService expenseService) {
    this.expenseService = expenseService;
  }

  public ExpenseStatistics getStatistics(
      Long telegramId,
      LocalDateTime start,
      LocalDateTime end) {

    List<Expense> expenses = expenseService.getExpensesByPeriod(
        telegramId, start, end);

    BigDecimal totalAmount = BigDecimal.ZERO;

    Map<ExpenseCategory, BigDecimal> amountsByCategory = new EnumMap<>(ExpenseCategory.class);

    Map<ExpenseCategory, BigDecimal> percentagesByCategory = new EnumMap<>(ExpenseCategory.class);

    for (Expense expense : expenses) {
      BigDecimal amount = expense.getAmountInRub();

      totalAmount = totalAmount.add(amount);

      amountsByCategory.merge(
          expense.getCategory(),
          amount,
          BigDecimal::add);
    }

    for (Map.Entry<ExpenseCategory, BigDecimal> entry : amountsByCategory.entrySet()) {

      BigDecimal percentage = BigDecimal.ZERO;

      if (totalAmount.signum() > 0) {
        percentage = entry.getValue()
            .multiply(BigDecimal.valueOf(100))
            .divide(totalAmount, 2, RoundingMode.HALF_UP);
      }

      percentagesByCategory.put(
          entry.getKey(), percentage);
    }

    return new ExpenseStatistics(
        totalAmount,
        expenses.size(),
        Map.copyOf(amountsByCategory),
        Map.copyOf(percentagesByCategory));
  }
}