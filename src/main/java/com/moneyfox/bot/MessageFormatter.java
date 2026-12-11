package com.moneyfox.bot;

import com.moneyfox.expense.Expense;
import com.moneyfox.expense.ExpenseCategory;
import com.moneyfox.expense.ExpenseStatistics;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public final class MessageFormatter {

  private static final int MAX_MESSAGE_LENGTH = 3800;

  private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM HH:mm");

  private static final DecimalFormatSymbols SYMBOLS = new DecimalFormatSymbols();

  static {
    SYMBOLS.setGroupingSeparator('\u00A0');
    SYMBOLS.setDecimalSeparator(',');
  }

  private MessageFormatter() {}

  public static String escapeHtml(String text) {
    if (text == null) {
      return "";
    }

    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  public static String money(BigDecimal value) {
    BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
    boolean whole = rounded.stripTrailingZeros().scale() <= 0;

    return new DecimalFormat(whole ? "#,##0" : "#,##0.00", SYMBOLS).format(rounded);
  }

  public static String rub(BigDecimal value) {
    return money(value) + " ₽";
  }

  public static String rate(BigDecimal rate) {
    int scale = rate.compareTo(BigDecimal.ONE) >= 0 ? 2 : 4;

    return new DecimalFormat(scale == 2 ? "#,##0.00" : "#,##0.0000", SYMBOLS)
        .format(rate.setScale(scale, RoundingMode.HALF_UP));
  }

  public static String percent(BigDecimal value) {
    return value
            .setScale(1, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',')
        + "%";
  }

  public static String category(ExpenseCategory category) {
    return switch (category) {
      case GROCERIES -> "🛒 Продукты";
      case CAFE -> "☕ Кафе и рестораны";
      case TRANSPORT -> "🚕 Транспорт";
      case ENTERTAINMENT -> "🎬 Развлечения";
      case CLOTHING -> "👕 Одежда";
      case HEALTH -> "💊 Здоровье";
      case EDUCATION -> "📚 Образование";
      case HOUSING -> "🏠 Жильё и ЖКХ";
      case OTHER -> "📦 Прочее";
    };
  }

  public static String expenseAmount(Expense expense) {

    if ("RUB".equals(expense.getCurrency())) {
      return rub(expense.getAmount());
    }

    return money(expense.getAmount())
        + " "
        + expense.getCurrency()
        + " (≈ "
        + rub(expense.getAmountInRub())
        + ")";
  }

  public static String expenseAdded(Expense expense) {
    return "✅ <b>Расход успешно добавлен!</b>\n"
        + "Название: "
        + escapeHtml(expense.getDescription())
        + "\n"
        + "Сумма: "
        + expenseAmount(expense)
        + "\n"
        + "Категория: "
        + category(expense.getCategory())
        + "\n"
        + "ID: #"
        + expense.getId();
  }

  public static String expenseLine(Expense expense) {
    return "<b>#"
        + expense.getId()
        + "</b> · "
        + DATE_TIME.format(expense.getCreatedAt())
        + "\n"
        + escapeHtml(expense.getDescription())
        + " — "
        + expenseAmount(expense)
        + "\n"
        + category(expense.getCategory());
  }

  public static String history(List<Expense> shown, int totalCount) {

    if (shown.isEmpty()) {
      return "Пока расходов нет 🦊\nДобавьте первый командой /add";
    }

    StringBuilder text = new StringBuilder("📅 <b>История расходов</b>\n");
    int printed = 0;

    for (Expense expense : shown) {
      String entry = "\n" + expenseLine(expense) + "\n";

      if (text.length() + entry.length() > MAX_MESSAGE_LENGTH) {
        break;
      }

      text.append(entry);
      printed++;
    }

    text.append("\nПоказано ").append(printed).append(" из ").append(totalCount).append(".");
    text.append("\nУдалить операцию: /delete <i>ID</i>");

    return text.toString();
  }

  public static String statistics(
      StatsPeriod period, LocalDate today, ExpenseStatistics statistics) {

    StringBuilder text = new StringBuilder();

    text.append("📊 <b>Статистика: ")
        .append(period.getLabel())
        .append("</b>\n")
        .append(period.describe(today))
        .append("\n\n");

    if (statistics.expenseCount() == 0) {
      return text.append("За этот период расходов нет 🦊").toString();
    }

    text.append("Всего потрачено: <b>")
        .append(rub(statistics.totalAmount()))
        .append("</b>\n")
        .append("Операций: ")
        .append(statistics.expenseCount())
        .append("\n\n");

    statistics.amountsByCategory().entrySet().stream()
        .sorted(Map.Entry.<ExpenseCategory, BigDecimal>comparingByValue().reversed())
        .forEach(entry ->
            text.append(category(entry.getKey()))
                .append(" — ")
                .append(rub(entry.getValue()))
                .append(" (")
                .append(
                    percent(
                        statistics
                            .percentagesByCategory()
                            .getOrDefault(entry.getKey(), BigDecimal.ZERO)))
                .append(")\n"));

    return text.toString().stripTrailing();
  }
}
