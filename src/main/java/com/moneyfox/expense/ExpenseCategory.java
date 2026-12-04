package com.moneyfox.expense;

public enum ExpenseCategory {

  GROCERIES("Продукты"),
  CAFE("Кафе и рестораны"),
  TRANSPORT("Транспорт"),
  ENTERTAINMENT("Развлечения"),
  CLOTHING("Одежда"),
  HEALTH("Здоровье"),
  EDUCATION("Образование"),
  HOUSING("Жильё и коммунальные услуги"),
  OTHER("Прочее");

  private final String displayName;

  ExpenseCategory(String displayName) {
    this.displayName = displayName;
  }

  public String getDisplayName() {
    return displayName;
  }
}