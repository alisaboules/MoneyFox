package com.moneyfox.bot;

import com.moneyfox.user.TelegramUser;
import com.moneyfox.user.UserService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class MoneyFoxBot implements LongPollingUpdateConsumer {

    private static final Logger logger = LoggerFactory.getLogger(MoneyFoxBot.class);

    private final UserService userService;
    private final TelegramClient telegramClient;

    public MoneyFoxBot(
            UserService userService,
            @Value("${telegram.token}") String botToken) {
        this.userService = userService;
        this.telegramClient = new OkHttpTelegramClient(botToken);
    }

    @Override
    public void consume(List<Update> updates) {
        for (Update update : updates) {
            processUpdate(update);
        }
    }

    private void processUpdate(Update update) {

        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        String text = update.getMessage().getText().trim();

        Long chatId = update.getMessage().getChatId();

        Long telegramId = update.getMessage()
                .getFrom()
                .getId();

        switch (text.split("\\s+")[0].split("@")[0]) {

            case "/start" -> handleStart(update, chatId, telegramId);

            case "/help" -> handleHelp(chatId);

            default -> sendMessage(
                    chatId,
                    "Я пока не знаю такую команду 😔\n"
                            + "Напиши /help, чтобы посмотреть доступные команды.");
        }
    }

    private void handleStart(
            Update update,
            Long chatId,
            Long telegramId) {

        var telegram = update.getMessage().getFrom();

        TelegramUser user = userService.registerUser(
                telegramId,
                telegram.getUserName(),
                telegram.getFirstName(),
                telegram.getLastName());

        String name = user.getFirstName() != null
                ? user.getFirstName()
                : "друг";

        String message = """
                Привет, %s! 🦊

                Я MoneyFox — твой финансовый помощник.

                Я помогу тебе:

                💰 Записывать расходы
                📊 Анализировать финансы
                📅 Следить за историей операций
                💱 Узнавать курсы валют

                Давай начнём!

                Напиши /help, чтобы посмотреть команды.
                """.formatted(name);

        sendMessage(chatId, message);

        logger.info(
                "Пользователь зарегистрирован: telegramId={}",
                telegramId);
    }

    private void handleHelp(Long chatId) {

        String message = """
                🦊 MoneyFox — список команд

                /start — Начать работу
                /help — Список команд
                /add — Добавить расход
                /history — История расходов
                /today — Расходы за сегодня
                /month — Статистика за месяц
                /delete — Удалить операцию
                /rate — Курс валют
                /convert — Конвертация валют
                """;

        sendMessage(chatId, message);
    }

    private void sendMessage(Long chatId, String text) {

        SendMessage message = SendMessage.builder()
                .chatId(chatId.toString())
                .text(text)
                .build();

        try {
            telegramClient.execute(message);
        } catch (TelegramApiException exception) {
            logger.error(
                    "Не удалось отправить сообщение в Telegram",
                    exception);
        }
    }
}