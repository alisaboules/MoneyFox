package com.moneyfox.bot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

public enum StatsPeriod {

  TODAY("Сегодня"),
  WEEK("Неделя"),
  MONTH("Месяц"),
  YEAR("Год");

  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

  private final String label;

  StatsPeriod(String label) {
    this.label = label;
  }

  public String getLabel() {
    return label;
  }

  public LocalDate firstDay(LocalDate today) {
    return switch (this) {
      case TODAY -> today;
      case WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
      case MONTH -> today.withDayOfMonth(1);
      case YEAR -> today.withDayOfYear(1);
    };
  }

  public LocalDate dayAfterLast(LocalDate today) {
    LocalDate first = firstDay(today);

    return switch (this) {
      case TODAY -> first.plusDays(1);
      case WEEK -> first.plusWeeks(1);
      case MONTH -> first.plusMonths(1);
      case YEAR -> first.plusYears(1);
    };
  }

  public LocalDateTime start(LocalDate today) {
    return firstDay(today).atStartOfDay();
  }

  public LocalDateTime end(LocalDate today) {
    return dayAfterLast(today).atStartOfDay();
  }

  public String describe(LocalDate today) {
    LocalDate first = firstDay(today);
    LocalDate last = dayAfterLast(today).minusDays(1);

    if (first.equals(last)) {
      return DATE.format(first);
    }

    return DATE.format(first) + " – " + DATE.format(last);
  }
}
