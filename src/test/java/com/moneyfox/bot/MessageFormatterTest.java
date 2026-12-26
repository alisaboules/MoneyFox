package com.moneyfox.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.moneyfox.expense.Expense;
import com.moneyfox.expense.ExpenseCategory;
import com.moneyfox.expense.ExpenseStatistics;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MessageFormatterTest {

  private static final String NBSP = "\u00A0";

  private static Expense expense(
      long id, String name, String amount, String currency, String rub, ExpenseCategory category)
      throws Exception {
    Expense expense =
        new Expense(null, name, new BigDecimal(amount), currency, new BigDecimal(rub), category);
    Field idField = Expense.class.getDeclaredField("id");
    idField.setAccessible(true);
    idField.set(expense, id);
    return expense;
  }

  @Test
  void moneyFormatting() {
    assertEquals("150", MessageFormatter.money(new BigDecimal("150.00")));
    assertEquals("150,50", MessageFormatter.money(new BigDecimal("150.5")));
    assertEquals("1" + NBSP + "500", MessageFormatter.money(new BigDecimal("1500")));
    assertEquals(
        "1" + NBSP + "234" + NBSP + "567,89",
        MessageFormatter.money(new BigDecimal("1234567.891")));
    assertEquals("150 ₽", MessageFormatter.rub(new BigDecimal("150")));
  }

  @Test
  void rateFormatting() {
    assertEquals("80,12", MessageFormatter.rate(new BigDecimal("80.1234")));
    assertEquals("0,5412", MessageFormatter.rate(new BigDecimal("0.54123")));
  }

  @Test
  void percentFormatting() {
    assertEquals("60%", MessageFormatter.percent(new BigDecimal("60.00")));
    assertEquals("33,3%", MessageFormatter.percent(new BigDecimal("33.33")));
    assertEquals("0%", MessageFormatter.percent(BigDecimal.ZERO));
  }

  @Test
  void htmlIsEscaped() {
    assertEquals("a &lt;b&gt; &amp; c", MessageFormatter.escapeHtml("a <b> & c"));
  }

  @Test
  void everyCategoryHasLabel() {
    for (ExpenseCategory category : ExpenseCategory.values()) {
      assertTrue(MessageFormatter.category(category).length() > 2);
    }
  }

  @Test
  void expenseAddedInRubles() throws Exception {
    String text =
        MessageFormatter.expenseAdded(
            expense(5, "Макароны", "150", "RUB", "150", ExpenseCategory.GROCERIES));

    assertTrue(text.contains("Расход успешно добавлен!"));
    assertTrue(text.contains("Название: Макароны"));
    assertTrue(text.contains("Сумма: 150 ₽"));
    assertTrue(text.contains("Категория: 🛒 Продукты"));
    assertTrue(text.contains("#5"));
  }

  @Test
  void expenseInForeignCurrencyShowsRubles() throws Exception {
    String text =
        MessageFormatter.expenseAmount(
            expense(1, "Кофе", "10", "USD", "800", ExpenseCategory.CAFE));

    assertEquals("10 USD (≈ 800 ₽)", text);
  }

  @Test
  void userTextInExpenseIsEscaped() throws Exception {
    String text =
        MessageFormatter.expenseAdded(
            expense(1, "<b>hack</b>", "1", "RUB", "1", ExpenseCategory.OTHER));

    assertTrue(text.contains("&lt;b&gt;hack&lt;/b&gt;"));
  }

  @Test
  void emptyHistory() {
    assertTrue(MessageFormatter.history(List.of(), 0).contains("/add"));
  }

  @Test
  void historyIsTrimmedToTelegramLimit() throws Exception {
    List<Expense> expenses = new ArrayList<>();
    for (int i = 1; i <= 30; i++) {
      expenses.add(expense(i, "x".repeat(255), "100", "RUB", "100", ExpenseCategory.OTHER));
    }

    String text = MessageFormatter.history(expenses, 30);

    assertTrue(text.length() < 4096, "length=" + text.length());
    assertTrue(text.contains("из 30"));
  }

  @Test
  void statisticsForEmptyPeriod() {
    var statistics = new ExpenseStatistics(BigDecimal.ZERO, 0, Map.of(), Map.of());

    String text =
        MessageFormatter.statistics(StatsPeriod.MONTH, LocalDate.of(2026, 12, 10), statistics);

    assertTrue(text.contains("расходов нет"));
  }

  @Test
  void statisticsAreSortedByAmount() {
    Map<ExpenseCategory, BigDecimal> amounts = new EnumMap<>(ExpenseCategory.class);
    amounts.put(ExpenseCategory.CAFE, new BigDecimal("200"));
    amounts.put(ExpenseCategory.GROCERIES, new BigDecimal("800"));

    Map<ExpenseCategory, BigDecimal> percents = new EnumMap<>(ExpenseCategory.class);
    percents.put(ExpenseCategory.CAFE, new BigDecimal("20.00"));
    percents.put(ExpenseCategory.GROCERIES, new BigDecimal("80.00"));

    var statistics = new ExpenseStatistics(new BigDecimal("1000"), 3, amounts, percents);

    String text =
        MessageFormatter.statistics(StatsPeriod.TODAY, LocalDate.of(2026, 12, 10), statistics);

    assertTrue(text.contains("Всего потрачено: <b>1" + NBSP + "000 ₽</b>"), text);
    assertTrue(text.contains("Операций: 3"));
    assertTrue(text.indexOf("Продукты") < text.indexOf("Кафе"));
    assertTrue(text.contains("(80%)"));
    assertTrue(text.contains("(20%)"));
  }
}
