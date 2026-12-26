package com.moneyfox.bot;

import java.math.BigDecimal;

final class Conversation {

  enum Step {
    WAITING_DESCRIPTION,
    WAITING_AMOUNT,
    WAITING_CATEGORY,
    WAITING_DELETE_ID
  }

  Step step;
  String description;
  BigDecimal amount;
  String currency;
  BigDecimal amountInRub;

  Conversation(Step step) {
    this.step = step;
  }
}
