package com.moneyfox.bot;

import com.moneyfox.expense.Expense;
import com.moneyfox.expense.ExpenseService;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class HistoryHandler {

  private static final int DEFAULT_HISTORY_SIZE = 10;
  private static final int MAX_HISTORY_SIZE = 30;
  private static final int DELETE_HINT_SIZE = 5;

  private final ConversationStore conversations;
  private final TelegramSender sender;
  private final ExpenseService expenseService;

  HistoryHandler(
      ConversationStore conversations, TelegramSender sender, ExpenseService expenseService) {
    this.conversations = conversations;
    this.sender = sender;
    this.expenseService = expenseService;
  }

  void showHistory(Long chatId, Long telegramId, List<String> args) {

    int limit = DEFAULT_HISTORY_SIZE;

    if (!args.isEmpty()) {
      try {
        limit = Integer.parseInt(args.get(0));
      } catch (NumberFormatException exception) {
        throw new IllegalArgumentException("Укажите число операций, например: /history 20");
      }

      if (limit < 1 || limit > MAX_HISTORY_SIZE) {
        throw new IllegalArgumentException(
            "Можно показать от 1 до " + MAX_HISTORY_SIZE + " операций");
      }
    }

    List<Expense> history = expenseService.getHistory(telegramId);
    List<Expense> shown = history.subList(0, Math.min(limit, history.size()));

    sender.sendHtml(chatId, MessageFormatter.history(shown, history.size()), null);
  }

  void delete(Long chatId, Long telegramId, List<String> args) {

    if (!args.isEmpty()) {
      deleteById(chatId, telegramId, args.get(0));
      return;
    }

    List<Expense> history = expenseService.getHistory(telegramId);

    if (history.isEmpty()) {
      sender.sendMessage(chatId, "Удалять пока нечего: расходов нет 🦊");
      return;
    }

    StringBuilder text = new StringBuilder("Введите ID операции, которую нужно удалить.\n");
    text.append("Последние операции:\n");

    for (Expense expense : history.subList(0, Math.min(DELETE_HINT_SIZE, history.size()))) {
      text.append("\n").append(MessageFormatter.expenseLine(expense)).append("\n");
    }

    text.append("\nПолный список — /history. Отмена — /cancel.");

    conversations.start(telegramId, Conversation.Step.WAITING_DELETE_ID);
    sender.sendHtml(chatId, text.toString(), null);
  }

  void onDeleteId(Long chatId, Long telegramId, String text) {
    deleteById(chatId, telegramId, text);
    conversations.clear(telegramId);
  }

  private void deleteById(Long chatId, Long telegramId, String rawId) {

    long id;

    try {
      id = Long.parseLong(rawId.strip().replaceFirst("^#", ""));
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(
          "ID должен быть числом, например: /delete 12. ID видно в /history");
    }

    if (expenseService.deleteExpense(telegramId, id)) {
      sender.sendMessage(chatId, "🗑 Операция #" + id + " удалена");
    } else {
      sender.sendMessage(chatId, "Операция #" + id + " не найдена. Посмотреть ID можно в /history");
    }
  }
}
