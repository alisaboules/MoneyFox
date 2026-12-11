package com.moneyfox.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<TelegramUser, Long> {

  Optional<TelegramUser> findByTelegramId(Long telegramId);

  boolean existsByTelegramId(Long telegramId);
}
