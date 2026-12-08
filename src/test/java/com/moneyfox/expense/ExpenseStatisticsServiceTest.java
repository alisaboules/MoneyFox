package com.moneyfox.expense;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExpenseStatisticsServiceTest {

  private ExpenseService expenseService;
  private ExpenseStatisticsService statisticsService;

  private static final Long TELEGRAM_ID = 123456789L;

  private static final LocalDateTime START = LocalDateTime.of(2026, 12, 1, 0, 0);

  private static final LocalDateTime END = LocalDateTime.of(2027, 1, 1, 0, 0);

  @BeforeEach
  void setUp() {
    expenseService = mock(ExpenseService.class);
    statisticsService = new ExpenseStatisticsService(expenseService);
  }

  private Expense createExpense(
      String amount,
      ExpenseCategory category) {

    Expense expense = mock(Expense.class);

    when(expense.getAmountInRub())
        .thenReturn(new BigDecimal(amount));

    when(expense.getCategory())
        .thenReturn(category);

    return expense;
  }

  @Test
  void shouldCalculateTotalAmount() {
    List<Expense> expenses = List.of(
        createExpense("100.00", ExpenseCategory.GROCERIES),
        createExpense("250.00", ExpenseCategory.CAFE),
        createExpense("450.00", ExpenseCategory.TRANSPORT));

    when(expenseService.getExpensesByPeriod(
        TELEGRAM_ID, START, END))
        .thenReturn(expenses);

    ExpenseStatistics result = statisticsService.getStatistics(
        TELEGRAM_ID, START, END);

    assertEquals(
        new BigDecimal("800.00"),
        result.totalAmount());
  }

  @Test
  void shouldCountExpenses() {
    List<Expense> expenses = List.of(
        createExpense("100", ExpenseCategory.GROCERIES),
        createExpense("250", ExpenseCategory.CAFE),
        createExpense("450", ExpenseCategory.TRANSPORT));

    when(expenseService.getExpensesByPeriod(
        TELEGRAM_ID, START, END))
        .thenReturn(expenses);

    ExpenseStatistics result = statisticsService.getStatistics(
        TELEGRAM_ID, START, END);

    assertEquals(3, result.expenseCount());
  }

  @Test
  void shouldGroupExpensesByCategory() {
    List<Expense> expenses = List.of(
        createExpense("100", ExpenseCategory.GROCERIES),
        createExpense("200", ExpenseCategory.GROCERIES),
        createExpense("700", ExpenseCategory.CAFE));

    when(expenseService.getExpensesByPeriod(
        TELEGRAM_ID, START, END))
        .thenReturn(expenses);

    ExpenseStatistics result = statisticsService.getStatistics(
        TELEGRAM_ID, START, END);

    assertEquals(2, result.amountsByCategory().size());

    assertEquals(
        new BigDecimal("300"),
        result.amountsByCategory().get(
            ExpenseCategory.GROCERIES));

    assertEquals(
        new BigDecimal("700"),
        result.amountsByCategory().get(
            ExpenseCategory.CAFE));
  }

  @Test
  void shouldCalculatePercentages() {
    List<Expense> expenses = List.of(
        createExpense("300", ExpenseCategory.GROCERIES),
        createExpense("700", ExpenseCategory.CAFE));

    when(expenseService.getExpensesByPeriod(
        TELEGRAM_ID, START, END))
        .thenReturn(expenses);

    ExpenseStatistics result = statisticsService.getStatistics(
        TELEGRAM_ID, START, END);

    assertEquals(
        new BigDecimal("30.00"),
        result.percentagesByCategory().get(
            ExpenseCategory.GROCERIES));

    assertEquals(
        new BigDecimal("70.00"),
        result.percentagesByCategory().get(
            ExpenseCategory.CAFE));
  }

  @Test
  void shouldUseAmountInRub() {
    Expense expense = mock(Expense.class);

    when(expense.getAmount())
        .thenReturn(new BigDecimal("10"));

    when(expense.getAmountInRub())
        .thenReturn(new BigDecimal("950"));

    when(expense.getCategory())
        .thenReturn(ExpenseCategory.EDUCATION);

    when(expenseService.getExpensesByPeriod(
        TELEGRAM_ID, START, END))
        .thenReturn(List.of(expense));

    ExpenseStatistics result = statisticsService.getStatistics(
        TELEGRAM_ID, START, END);

    assertEquals(
        new BigDecimal("950"),
        result.totalAmount());

    verify(expense, never()).getAmount();
  }

  @Test
  void shouldReturnEmptyStatistics() {
    when(expenseService.getExpensesByPeriod(
        TELEGRAM_ID, START, END))
        .thenReturn(List.of());

    ExpenseStatistics result = statisticsService.getStatistics(
        TELEGRAM_ID, START, END);

    assertEquals(BigDecimal.ZERO, result.totalAmount());
    assertEquals(0, result.expenseCount());
    assertTrue(result.amountsByCategory().isEmpty());
    assertTrue(result.percentagesByCategory().isEmpty());
  }

  @Test
  void shouldHandleZeroTotalAmount() {
    List<Expense> expenses = List.of(
        createExpense("0", ExpenseCategory.OTHER));

    when(expenseService.getExpensesByPeriod(
        TELEGRAM_ID, START, END))
        .thenReturn(expenses);

    ExpenseStatistics result = statisticsService.getStatistics(
        TELEGRAM_ID, START, END);

    assertEquals(BigDecimal.ZERO, result.totalAmount());

    assertEquals(
        BigDecimal.ZERO,
        result.percentagesByCategory().get(
            ExpenseCategory.OTHER));
  }

  @Test
  void shouldPassCorrectPeriod() {
    when(expenseService.getExpensesByPeriod(
        TELEGRAM_ID, START, END))
        .thenReturn(List.of());

    statisticsService.getStatistics(
        TELEGRAM_ID, START, END);

    verify(expenseService).getExpensesByPeriod(
        TELEGRAM_ID, START, END);
  }
}