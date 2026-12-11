package com.moneyfox.bot;

import com.moneyfox.currency.CurrencyService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
class CurrencyHandler {

  private static final List<String> DEFAULT_RATE_CURRENCIES = List.of("USD", "EUR", "CNY");

  private final TelegramSender sender;
  private final CurrencyService currencyService;

  CurrencyHandler(TelegramSender sender, CurrencyService currencyService) {
    this.sender = sender;
    this.currencyService = currencyService;
  }

  void rate(Long chatId, List<String> args) {

    List<String> currencies =
        args.isEmpty() ? DEFAULT_RATE_CURRENCIES : List.of(args.get(0).toUpperCase(Locale.ROOT));

    StringBuilder text = new StringBuilder("💱 <b>Курсы валют</b>\n\n");

    for (String currency : currencies) {

      if (CurrencyService.RUB.equals(currency)) {
        sender.sendMessage(chatId, "RUB — это и есть рубль 🙂 Попробуйте, например, /rate USD");
        return;
      }

      BigDecimal rate = currencyService.getRate(currency, CurrencyService.RUB);

      text.append("1 ")
          .append(currency)
          .append(" = ")
          .append(MessageFormatter.rate(rate))
          .append(" ₽\n");
    }

    text.append("\nИсточник: Frankfurter (frankfurter.dev)");

    sender.sendHtml(chatId, text.toString(), null);
  }

  void convert(Long chatId, List<String> args) {

    String usage =
        "Формат: /convert <i>сумма</i> <i>валюта</i> [<i>в какую</i>]\n"
            + "Например: /convert 100 USD или /convert 100 USD EUR\n"
            + "Если вторая валюта не указана, конвертирую в рубли.";

    if (args.isEmpty()) {
      sender.sendHtml(chatId, usage, null);
      return;
    }

    String source = args.size() >= 2 ? args.get(0) + " " + args.get(1) : args.get(0);
    String target = args.size() >= 3 ? args.get(2).toUpperCase(Locale.ROOT) : CurrencyService.RUB;

    AmountParser.ParsedAmount parsed = AmountParser.parse(source);

    BigDecimal result = currencyService.convert(parsed.amount(), parsed.currency(), target);

    String resultText =
        CurrencyService.RUB.equals(target)
            ? MessageFormatter.rub(result)
            : MessageFormatter.money(result) + " " + target;

    sender.sendMessage(
        chatId,
        "💱 "
            + MessageFormatter.money(parsed.amount())
            + " "
            + parsed.currency()
            + " = "
            + resultText);
  }
}
