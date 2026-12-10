package com.moneyfox.bot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

@Component
class TelegramSender {

  private static final Logger logger = LoggerFactory.getLogger(TelegramSender.class);

  private final TelegramClient telegramClient;

  TelegramSender(@Value("${telegram.token}") String botToken) {
    this.telegramClient = new OkHttpTelegramClient(botToken);
  }

  void sendMessage(Long chatId, String text) {

    SendMessage message = SendMessage.builder()
        .chatId(chatId.toString())
        .text(text)
        .build();

    execute(() -> telegramClient.execute(message));
  }

  void sendHtml(Long chatId, String text, InlineKeyboardMarkup keyboard) {

    SendMessage message = SendMessage.builder()
        .chatId(chatId.toString())
        .text(text)
        .parseMode("HTML")
        .replyMarkup(keyboard)
        .build();

    execute(() -> telegramClient.execute(message));
  }

  void editMessage(
      Long chatId,
      Integer messageId,
      String text,
      InlineKeyboardMarkup keyboard) {

    EditMessageText message = EditMessageText.builder()
        .chatId(chatId.toString())
        .messageId(messageId)
        .text(text)
        .parseMode("HTML")
        .replyMarkup(keyboard)
        .build();

    execute(() -> telegramClient.execute(message));
  }

  void answerCallback(String callbackQueryId) {

    AnswerCallbackQuery answer = AnswerCallbackQuery.builder()
        .callbackQueryId(callbackQueryId)
        .build();

    execute(() -> telegramClient.execute(answer));
  }

  @FunctionalInterface
  private interface TelegramCall {
    void run() throws TelegramApiException;
  }

  private void execute(TelegramCall call) {
    try {
      call.run();
    } catch (TelegramApiException exception) {
      if (exception.getMessage() != null
          && exception.getMessage().contains("message is not modified")) {
        return;
      }

      logger.error("Не удалось выполнить запрос к Telegram", exception);
    }
  }
}
