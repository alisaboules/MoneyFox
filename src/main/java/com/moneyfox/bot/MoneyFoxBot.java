package com.moneyfox.bot;

import com.moneyfox.currency.CurrencyServiceException;
import com.moneyfox.user.TelegramUser;
import com.moneyfox.user.UserService;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;

@Component
public class MoneyFoxBot implements LongPollingUpdateConsumer {

  private static final Logger logger = LoggerFactory.getLogger(MoneyFoxBot.class);

  private static final Set<String> COMMANDS =
      Set.of(
          "/start",
          "/help",
          "/add",
          "/history",
          "/today",
          "/month",
          "/stats",
          "/delete",
          "/rate",
          "/convert",
          "/cancel");

  private final UserService userService;
  private final ConversationStore conversations;
  private final TelegramSender sender;
  private final AddExpenseHandler addExpenseHandler;
  private final HistoryHandler historyHandler;
  private final StatisticsHandler statisticsHandler;
  private final CurrencyHandler currencyHandler;

  public MoneyFoxBot(
      UserService userService,
      ConversationStore conversations,
      TelegramSender sender,
      AddExpenseHandler addExpenseHandler,
      HistoryHandler historyHandler,
      StatisticsHandler statisticsHandler,
      CurrencyHandler currencyHandler) {
    this.userService = userService;
    this.conversations = conversations;
    this.sender = sender;
    this.addExpenseHandler = addExpenseHandler;
    this.historyHandler = historyHandler;
    this.statisticsHandler = statisticsHandler;
    this.currencyHandler = currencyHandler;
  }

  @Override
  public void consume(List<Update> updates) {
    for (Update update : updates) {
      processUpdate(update);
    }
  }

  private void processUpdate(Update update) {

    if (update.hasCallbackQuery()) {
      handleCallback(update.getCallbackQuery());
      return;
    }

    if (update.hasMessage() && update.getMessage().hasText()) {
      handleMessage(update);
    }
  }

  private void handleMessage(Update update) {

    String text = update.getMessage().getText().trim();
    Long chatId = update.getMessage().getChatId();
    User from = update.getMessage().getFrom();
    Long telegramId = from.getId();

    try {
      TelegramUser user =
          userService.registerUser(
              telegramId, from.getUserName(), from.getFirstName(), from.getLastName());

      if (text.startsWith("/")) {
        handleCommand(chatId, telegramId, user, text);
      } else {
        handleFreeText(chatId, telegramId, text);
      }

    } catch (Exception exception) {
      handleError(chatId, exception);
    }
  }

  private void handleCommand(Long chatId, Long telegramId, TelegramUser user, String text) {

    String[] parts = text.split("\\s+");
    String command = parts[0].split("@")[0].toLowerCase(Locale.ROOT);
    List<String> args = List.of(parts).subList(1, parts.length);

    if (COMMANDS.contains(command)) {
      conversations.clear(telegramId);
    }

    switch (command) {
      case "/start" -> handleStart(chatId, user);
      case "/help" -> handleHelp(chatId);
      case "/add" -> addExpenseHandler.start(chatId, telegramId);
      case "/history" -> historyHandler.showHistory(chatId, telegramId, args);
      case "/delete" -> historyHandler.delete(chatId, telegramId, args);
      case "/today" -> statisticsHandler.show(chatId, telegramId, StatsPeriod.TODAY);
      case "/month" -> statisticsHandler.show(chatId, telegramId, StatsPeriod.MONTH);
      case "/stats" -> statisticsHandler.askPeriod(chatId);
      case "/rate" -> currencyHandler.rate(chatId, args);
      case "/convert" -> currencyHandler.convert(chatId, args);
      case "/cancel" -> sender.sendMessage(chatId, "Хорошо, отменил ✋");
      default ->
          sender.sendMessage(
              chatId,
              "Я пока не знаю такую команду 😔\n"
                  + "Напиши /help, чтобы посмотреть доступные команды.");
    }
  }

  private void handleFreeText(Long chatId, Long telegramId, String text) {

    Conversation conversation = conversations.get(telegramId);

    if (conversation == null) {
      sender.sendMessage(
          chatId,
          "Не понял 🤔 Напиши /add, чтобы добавить расход, "
              + "или /help, чтобы посмотреть все команды.");
      return;
    }

    switch (conversation.step) {
      case WAITING_DESCRIPTION -> addExpenseHandler.onDescription(chatId, conversation, text);
      case WAITING_AMOUNT -> addExpenseHandler.onAmount(chatId, conversation, text);
      case WAITING_CATEGORY ->
          sender.sendMessage(
              chatId, "Выберите категорию кнопкой выше 👆 или отмените добавление: /cancel");

      case WAITING_DELETE_ID -> historyHandler.onDeleteId(chatId, telegramId, text);
    }
  }

  private void handleStart(Long chatId, TelegramUser user) {

    String name = user.getFirstName() != null ? user.getFirstName() : "друг";

    String message =
        """
        Привет, %s! 🦊

        Я MoneyFox — твой финансовый помощник.

        Я помогу тебе:

        💰 Записывать расходы
        📊 Анализировать финансы
        📅 Следить за историей операций
        💱 Узнавать курсы валют

        Давай начнём!

        Напиши /help, чтобы посмотреть команды.
        """
            .formatted(name);

    sender.sendMessage(chatId, message);

    logger.info("Пользователь зарегистрирован: telegramId={}", user.getTelegramId());
  }

  private void handleHelp(Long chatId) {

    String message =
        """
        🦊 MoneyFox — список команд

        /start — Начать работу
        /help — Список команд
        /add — Добавить расход
        /history — История расходов (например, /history 20)
        /today — Расходы за сегодня
        /month — Статистика за месяц
        /stats — Статистика за выбранный период
        /delete — Удалить операцию (например, /delete 12)
        /rate — Курс валют (например, /rate USD)
        /convert — Конвертация валют (например, /convert 100 USD)
        /cancel — Отменить текущее действие
        """;

    sender.sendMessage(chatId, message);
  }

  private void handleCallback(CallbackQuery query) {

    sender.answerCallback(query.getId());

    if (query.getData() == null || query.getMessage() == null) {
      return;
    }

    String data = query.getData();
    Long telegramId = query.getFrom().getId();
    Long chatId = query.getMessage().getChatId();
    Integer messageId = query.getMessage().getMessageId();

    try {
      if (data.startsWith(AddExpenseHandler.CALLBACK_PREFIX)) {
        addExpenseHandler.onCategoryChosen(
            chatId,
            telegramId,
            messageId,
            data.substring(AddExpenseHandler.CALLBACK_PREFIX.length()));

      } else if (data.startsWith(StatisticsHandler.CALLBACK_PREFIX)) {
        statisticsHandler.onPeriodChosen(
            chatId,
            telegramId,
            messageId,
            data.substring(StatisticsHandler.CALLBACK_PREFIX.length()));
      }

    } catch (Exception exception) {
      handleError(chatId, exception);
    }
  }

  private void handleError(Long chatId, Exception exception) {

    if (exception instanceof IllegalArgumentException
        || exception instanceof CurrencyServiceException) {
      sender.sendMessage(chatId, "⚠️ " + exception.getMessage());
      return;
    }

    logger.error("Необработанная ошибка при обработке обновления", exception);

    sender.sendMessage(chatId, "😔 Что-то пошло не так. Попробуйте ещё раз чуть позже.");
  }
}
