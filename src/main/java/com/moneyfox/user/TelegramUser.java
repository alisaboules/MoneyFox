package com.moneyfox.user;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "telegram_users")
public class TelegramUser {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "telegram_id", nullable = false, unique = true)
  private Long telegramId;

  @Column(name = "username")
  private String username;

  @Column(name = "first_name")
  private String firstName;

  @Column(name = "last_name")
  private String lastName;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  public TelegramUser() {
  }

  public TelegramUser(
      Long telegramId,
      String username,
      String firstName,
      String lastName) {
    this.telegramId = telegramId;
    this.username = username;
    this.firstName = firstName;
    this.lastName = lastName;
    this.createdAt = LocalDateTime.now();
  }

  public Long getId() {
    return id;
  }

  public Long getTelegramId() {
    return telegramId;
  }

  public String getUsername() {
    return username;
  }

  public String getFirstName() {
    return firstName;
  }

  public String getLastName() {
    return lastName;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public void setFirstName(String firstName) {
    this.firstName = firstName;
  }

  public void setLastName(String lastName) {
    this.lastName = lastName;
  }
}