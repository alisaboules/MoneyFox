package com.moneyfox.expense;

import com.moneyfox.user.TelegramUser;
import com.moneyfox.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExpenseServiceTest {

  private ExpenseRepository expenseRepository;
  private UserService userService;
  private ExpenseService expenseService;
  private TelegramUser user;

  private static final Long TELEGRAM_ID = 123456789L;
  private static final Long USER_ID = 1L;

  @BeforeEach
  void setUp() {
    expenseRepository = mock(ExpenseRepository.class);
    userService = mock(UserService.class);
    user = mock(TelegramUser.class);

    expenseService = new ExpenseService(
        expenseRepository, userService);

    when(user.getId()).thenReturn(USER_ID);
    when(userService.getUser(TELEGRAM_ID))
        .thenReturn(user);

    when(expenseRepository.save(any(Expense.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
  }

  @Test
  void shouldAddExpense() {
    Expense expense = expenseService.addExpense(
        TELEGRAM_ID,
        "Кофе",
        new BigDecimal("250"),
        "RUB",
        null,
        ExpenseCategory.CAFE);

    assertEquals("Кофе", expense.getDescription());
    assertEquals(new BigDecimal("250.00"), expense.getAmount());
    assertEquals("RUB", expense.getCurrency());
    assertEquals(new BigDecimal("250.00"), expense.getAmountInRub());
    assertEquals(ExpenseCategory.CAFE, expense.getCategory());
    assertEquals(user, expense.getUser());

    verify(expenseRepository).save(expense);
  }

  @Test
  void shouldAddExpenseInForeignCurrency() {
    Expense expense = expenseService.addExpense(
        TELEGRAM_ID,
        "Книга",
        new BigDecimal("10"),
        "USD",
        new BigDecimal("950"),
        ExpenseCategory.EDUCATION);

    assertEquals(new BigDecimal("10.00"), expense.getAmount());
    assertEquals("USD", expense.getCurrency());
    assertEquals(new BigDecimal("950.00"), expense.getAmountInRub());
  }

  @Test
  void shouldRejectNegativeAmount() {
    assertThrows(IllegalArgumentException.class, () -> expenseService.addExpense(
        TELEGRAM_ID,
        "Кофе",
        new BigDecimal("-100"),
        "RUB",
        null,
        ExpenseCategory.CAFE));

    verify(expenseRepository, never()).save(any(Expense.class));
  }

  @Test
  void shouldRejectZeroAmount() {
    assertThrows(IllegalArgumentException.class, () -> expenseService.addExpense(
        TELEGRAM_ID,
        "Кофе",
        BigDecimal.ZERO,
        "RUB",
        null,
        ExpenseCategory.CAFE));

    verify(expenseRepository, never()).save(any(Expense.class));
  }

  @Test
  void shouldRejectEmptyDescription() {
    assertThrows(IllegalArgumentException.class, () -> expenseService.addExpense(
        TELEGRAM_ID,
        "   ",
        new BigDecimal("100"),
        "RUB",
        null,
        ExpenseCategory.OTHER));

    verify(expenseRepository, never()).save(any(Expense.class));
  }

  @Test
  void shouldRejectInvalidCurrency() {
    assertThrows(IllegalArgumentException.class, () -> expenseService.addExpense(
        TELEGRAM_ID,
        "Кофе",
        new BigDecimal("100"),
        "INVALID",
        null,
        ExpenseCategory.CAFE));

    verify(expenseRepository, never()).save(any(Expense.class));
  }

  @Test
  void shouldRoundAmount() {
    Expense expense = expenseService.addExpense(
        TELEGRAM_ID,
        "Кофе",
        new BigDecimal("125.126"),
        "RUB",
        null,
        ExpenseCategory.CAFE);

    assertEquals(new BigDecimal("125.13"), expense.getAmount());
    assertEquals(new BigDecimal("125.13"), expense.getAmountInRub());
  }

  @Test
  void shouldUseDefaultCategory() {
    Expense expense = expenseService.addExpense(
        TELEGRAM_ID,
        "Покупка",
        new BigDecimal("500"),
        "RUB",
        null,
        null);

    assertEquals(ExpenseCategory.OTHER, expense.getCategory());
  }

  @Test
  void shouldDeleteOwnExpense() {
    Expense expense = mock(Expense.class);

    when(expenseRepository.findByIdAndUser_Id(1L, USER_ID))
        .thenReturn(Optional.of(expense));

    assertTrue(expenseService.deleteExpense(TELEGRAM_ID, 1L));

    verify(expenseRepository).delete(expense);
  }

  @Test
  void shouldNotDeleteForeignOrMissingExpense() {
    when(expenseRepository.findByIdAndUser_Id(2L, USER_ID))
        .thenReturn(Optional.empty());

    assertFalse(expenseService.deleteExpense(TELEGRAM_ID, 2L));

    verify(expenseRepository, never()).delete(any(Expense.class));
  }

  @Test
  void shouldReturnUserHistory() {
    Expense expense = mock(Expense.class);
    List<Expense> expenses = List.of(expense);

    when(expenseRepository
        .findAllByUser_IdOrderByCreatedAtDesc(USER_ID))
        .thenReturn(expenses);

    assertEquals(
        expenses,
        expenseService.getHistory(TELEGRAM_ID));

    verify(expenseRepository)
        .findAllByUser_IdOrderByCreatedAtDesc(USER_ID);
  }

  @Test
  void shouldReturnExpensesByPeriod() {
    LocalDateTime start = LocalDateTime.of(2026, 12, 1, 0, 0);

    LocalDateTime end = LocalDateTime.of(2027, 1, 1, 0, 0);

    List<Expense> expenses = List.of(mock(Expense.class));

    when(expenseRepository
        .findAllByUser_IdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            USER_ID, start, end))
        .thenReturn(expenses);

    assertEquals(
        expenses,
        expenseService.getExpensesByPeriod(
            TELEGRAM_ID, start, end));

    verify(expenseRepository)
        .findAllByUser_IdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            USER_ID, start, end);
  }

  @Test
  void shouldRejectInvalidPeriod() {
    LocalDateTime start = LocalDateTime.of(2026, 12, 8, 0, 0);

    LocalDateTime end = LocalDateTime.of(2026, 12, 1, 0, 0);

    assertThrows(IllegalArgumentException.class, () -> expenseService.getExpensesByPeriod(
        TELEGRAM_ID, start, end));

    verifyNoInteractions(expenseRepository);
  }
}