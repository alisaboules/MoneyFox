package com.moneyfox.bot;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AmountParser {

  public record ParsedAmount(BigDecimal amount, String currency) {}

  private static final String DEFAULT_CURRENCY = "RUB";

  private static final int MAX_INTEGER_DIGITS = 13;

  private static final Pattern PATTERN =
      Pattern.compile("^(\\d+(?:[.,]\\d+)?)\\s*([A-Za-z]{3}|[₽$€])?$");

  private AmountParser() {}

  public static ParsedAmount parse(String input) {

    String text =
        input == null
            ? ""
            : input.replace('\u00A0', ' ').trim().replaceAll("(?<=\\d)\\s+(?=\\d)", "");

    Matcher matcher = PATTERN.matcher(text);

    if (!matcher.matches()) {
      throw new IllegalArgumentException(
          "Не удалось распознать сумму. Введите число, например: 150 или 10 USD");
    }

    BigDecimal amount = new BigDecimal(matcher.group(1).replace(',', '.'));

    if (amount.signum() <= 0) {
      throw new IllegalArgumentException("Сумма должна быть больше нуля");
    }

    if (amount.precision() - amount.scale() > MAX_INTEGER_DIGITS) {
      throw new IllegalArgumentException("Сумма слишком большая");
    }

    return new ParsedAmount(amount, currencyOf(matcher.group(2)));
  }

  private static String currencyOf(String raw) {

    if (raw == null) {
      return DEFAULT_CURRENCY;
    }

    return switch (raw) {
      case "₽" -> "RUB";
      case "$" -> "USD";
      case "€" -> "EUR";
      default -> raw.toUpperCase(Locale.ROOT);
    };
  }
}
