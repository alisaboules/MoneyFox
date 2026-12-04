package com.moneyfox.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<TelegramUser, Long> {

  Optional<TelegramUser> findByTelegramId(Long telegramId);

  boolean existsByTelegramId(Long telegramId);
}