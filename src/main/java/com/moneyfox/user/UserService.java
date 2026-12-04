package com.moneyfox.user;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

  private final UserRepository userRepository;

  public UserService(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Transactional
  public TelegramUser registerUser(
      Long telegramId,
      String username,
      String firstName,
      String lastName) {
    return userRepository.findByTelegramId(telegramId)
        .map(user -> {
          user.setUsername(username);
          user.setFirstName(firstName);
          user.setLastName(lastName);

          return userRepository.save(user);
        })
        .orElseGet(() -> {
          TelegramUser newUser = new TelegramUser(
              telegramId,
              username,
              firstName,
              lastName);

          return userRepository.save(newUser);
        });
  }

  @Transactional(readOnly = true)
  public TelegramUser getUser(Long telegramId) {
    return userRepository.findByTelegramId(telegramId)
        .orElseThrow(() -> new IllegalArgumentException(
            "Пользователь не найден: " + telegramId));
  }
}