package com.moneyfox.expense;

import com.moneyfox.user.TelegramUser;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "expenses")
public class Expense {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private TelegramUser user;

  @Column(nullable = false)
  private String description;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal amount;

  @Column(nullable = false, length = 3)
  private String currency;

  @Column(name = "amount_in_rub", nullable = false, precision = 19, scale = 2)
  private BigDecimal amountInRub;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ExpenseCategory category;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  protected Expense() {
  }

  public Expense(
      TelegramUser user,
      String description,
      BigDecimal amount,
      String currency,
      BigDecimal amountInRub,
      ExpenseCategory category) {

    this.user = user;
    this.description = description;
    this.amount = amount;
    this.currency = currency;
    this.amountInRub = amountInRub;
    this.category = category;
    this.createdAt = LocalDateTime.now();
  }

  public Long getId() {
    return id;
  }

  public TelegramUser getUser() {
    return user;
  }

  public String getDescription() {
    return description;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public String getCurrency() {
    return currency;
  }

  public BigDecimal getAmountInRub() {
    return amountInRub;
  }

  public ExpenseCategory getCategory() {
    return category;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}