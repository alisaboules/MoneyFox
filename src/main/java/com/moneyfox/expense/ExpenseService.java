package com.moneyfox.expense;

import com.moneyfox.user.TelegramUser;
import com.moneyfox.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class ExpenseService {

  private final ExpenseRepository expenseRepository;
  private final UserService userService;

  public ExpenseService(
      ExpenseRepository expenseRepository,
      UserService userService) {

    this.expenseRepository = expenseRepository;
    this.userService = userService;
  }

  @Transactional
  public Expense addExpense(
      Long telegramId,
      String description,
      BigDecimal amount,
      String currency,
      BigDecimal amountInRub,
      ExpenseCategory category) {

    if (description == null || description.isBlank()) {
      throw new IllegalArgumentException(
          "Название расхода не может быть пустым");
    }

    description = description.strip();

    if (description.length() > 255) {
      throw new IllegalArgumentException(
          "Название расхода слишком длинное");
    }

    if (amount == null || amount.signum() <= 0) {
      throw new IllegalArgumentException(
          "Сумма расхода должна быть больше нуля");
    }

    if (currency == null) {
      throw new IllegalArgumentException(
          "Необходимо указать валюту");
    }

    currency = currency.strip().toUpperCase(Locale.ROOT);

    if (!currency.matches("[A-Z]{3}")) {
      throw new IllegalArgumentException(
          "Некорректный код валюты");
    }

    if ("RUB".equals(currency)) {
      amountInRub = amount;
    }

    if (amountInRub == null || amountInRub.signum() < 0) {
      throw new IllegalArgumentException(
          "Некорректная сумма в рублях");
    }

    amount = amount.setScale(2, RoundingMode.HALF_UP);
    amountInRub = amountInRub.setScale(
        2, RoundingMode.HALF_UP);

    if (amount.signum() <= 0) {
      throw new IllegalArgumentException(
          "Сумма расхода слишком маленькая");
    }

    if (amount.precision() > 19 ||
        amountInRub.precision() > 19) {
      throw new IllegalArgumentException(
          "Сумма расхода слишком большая");
    }

    if (category == null) {
      category = ExpenseCategory.OTHER;
    }

    TelegramUser user = userService.getUser(telegramId);

    Expense expense = new Expense(
        user,
        description,
        amount,
        currency,
        amountInRub,
        category);

    return expenseRepository.save(expense);
  }

  @Transactional
  public boolean deleteExpense(
      Long telegramId,
      Long expenseId) {

    TelegramUser user = userService.getUser(telegramId);

    Optional<Expense> expense = expenseRepository.findByIdAndUser_Id(
        expenseId, user.getId());

    if (expense.isEmpty()) {
      return false;
    }

    expenseRepository.delete(expense.get());

    return true;
  }

  @Transactional(readOnly = true)
  public List<Expense> getHistory(Long telegramId) {

    TelegramUser user = userService.getUser(telegramId);

    return expenseRepository
        .findAllByUser_IdOrderByCreatedAtDesc(
            user.getId());
  }

  @Transactional(readOnly = true)
  public List<Expense> getExpensesByPeriod(
      Long telegramId,
      LocalDateTime start,
      LocalDateTime end) {

    if (start == null || end == null || !start.isBefore(end)) {
      throw new IllegalArgumentException(
          "Некорректный период расходов");
    }

    TelegramUser user = userService.getUser(telegramId);

    return expenseRepository
        .findAllByUser_IdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            user.getId(), start, end);
  }
}