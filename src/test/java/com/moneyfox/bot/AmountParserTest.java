package com.moneyfox.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class AmountParserTest {

  @Test
  void plainNumberMeansRubles() {
    var parsed = AmountParser.parse("150");
    assertEquals(new BigDecimal("150"), parsed.amount());
    assertEquals("RUB", parsed.currency());
  }

  @Test
  void commaAndDotAreDecimalSeparators() {
    assertEquals(new BigDecimal("150.5"), AmountParser.parse("150,5").amount());
    assertEquals(new BigDecimal("99.99"), AmountParser.parse("99.99").amount());
  }

  @Test
  void spaceBetweenDigitsIsThousandsSeparator() {
    assertEquals(new BigDecimal("1500"), AmountParser.parse("1 500").amount());
    assertEquals(new BigDecimal("1500"), AmountParser.parse("1\u00A0500").amount());
  }

  @Test
  void currencyCodeIsUppercased() {
    var parsed = AmountParser.parse("10 usd");
    assertEquals(new BigDecimal("10"), parsed.amount());
    assertEquals("USD", parsed.currency());
    assertEquals("EUR", AmountParser.parse("10eur").currency());
  }

  @Test
  void currencySymbolsAreSupported() {
    assertEquals("USD", AmountParser.parse("10$").currency());
    assertEquals("EUR", AmountParser.parse("99 €").currency());
    assertEquals("RUB", AmountParser.parse("500 ₽").currency());
  }

  @Test
  void garbageIsRejected() {
    for (String input :
        new String[] {"abc", "", "  ", "10 US", "10 USDD", "-5", "1.2.3", "десять"}) {
      assertThrows(IllegalArgumentException.class, () -> AmountParser.parse(input), input);
    }
    assertThrows(IllegalArgumentException.class, () -> AmountParser.parse(null));
  }

  @Test
  void zeroIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> AmountParser.parse("0"));
    assertThrows(IllegalArgumentException.class, () -> AmountParser.parse("0,00 USD"));
  }

  @Test
  void hugeAmountIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> AmountParser.parse("99999999999999999999"));
  }
}
