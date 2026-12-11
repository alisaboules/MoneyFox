package com.moneyfox.bot;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

import com.moneyfox.currency.CurrencyService;
import com.moneyfox.expense.Expense;
import com.moneyfox.expense.ExpenseCategory;
import com.moneyfox.expense.ExpenseService;

@Component
class AddExpenseHandler {

    static final String CALLBACK_PREFIX = "cat:";

    private static final Logger logger = LoggerFactory.getLogger(AddExpenseHandler.class);

    private static final int MAX_DESCRIPTION_LENGTH = 255;

    private final ConversationStore conversations;
    private final TelegramSender sender;
    private final ExpenseService expenseService;
    private final CurrencyService currencyService;

    AddExpenseHandler(
            ConversationStore conversations,
            TelegramSender sender,
            ExpenseService expenseService,
            CurrencyService currencyService) {
        this.conversations = conversations;
        this.sender = sender;
        this.expenseService = expenseService;
        this.currencyService = currencyService;
    }

    void start(Long chatId, Long telegramId) {
        conversations.start(telegramId, Conversation.Step.WAITING_DESCRIPTION);
        sender.sendMessage(chatId, "Введите название покупки:");
    }

    void onDescription(Long chatId, Conversation conversation, String text) {

        if (text.length() > MAX_DESCRIPTION_LENGTH) {
            sender.sendMessage(
                    chatId,
                    "⚠️ Название слишком длинное (максимум "
                            + MAX_DESCRIPTION_LENGTH + " символов). Введите покороче:");
            return;
        }

        conversation.description = text;
        conversation.step = Conversation.Step.WAITING_AMOUNT;

        sender.sendMessage(chatId, "Введите сумму расхода: ");
    }

    void onAmount(Long chatId, Conversation conversation, String text) {

        AmountParser.ParsedAmount parsed = AmountParser.parse(text);

        BigDecimal amountInRub;
        String conversionNote = "";

        if (CurrencyService.RUB.equals(parsed.currency())) {
            amountInRub = parsed.amount();
        } else {
            amountInRub = currencyService.convertToRub(parsed.amount(), parsed.currency());

            BigDecimal rate = currencyService.getRate(parsed.currency(), CurrencyService.RUB);

            conversionNote = "💱 " + MessageFormatter.money(parsed.amount()) + " "
                    + parsed.currency() + " ≈ " + MessageFormatter.rub(amountInRub)
                    + " (курс " + MessageFormatter.rate(rate) + ")\n\n";
        }

        conversation.amount = parsed.amount();
        conversation.currency = parsed.currency();
        conversation.amountInRub = amountInRub;
        conversation.step = Conversation.Step.WAITING_CATEGORY;

        sender.sendHtml(chatId, conversionNote + "Выберите категорию расхода:", categoryKeyboard());
    }

    void onCategoryChosen(
            Long chatId,
            Long telegramId,
            Integer messageId,
            String categoryName) {

        ExpenseCategory category;

        try {
            category = ExpenseCategory.valueOf(categoryName);
        } catch (IllegalArgumentException exception) {
            logger.warn("Неизвестная категория в callback: {}", categoryName);
            return;
        }

        Conversation conversation = conversations.get(telegramId);

        if (conversation == null
                || conversation.step != Conversation.Step.WAITING_CATEGORY
                || !conversations.take(telegramId, conversation)) {

            sender.sendMessage(chatId,"Эта операция уже неактуальна. Чтобы добавить расход, напишите /add");
            return;
        }

        Expense expense;

        try {
            expense = expenseService.addExpense(
                    telegramId,
                    conversation.description,
                    conversation.amount,
                    conversation.currency,
                    conversation.amountInRub,
                    category);

        } catch (RuntimeException exception) {
            conversations.put(telegramId, conversation);
            throw exception;
        }

        sender.editMessage(chatId, messageId, "Категория: " + MessageFormatter.category(category), null);

        sender.sendHtml(chatId, MessageFormatter.expenseAdded(expense), null);
    }

    private InlineKeyboardMarkup categoryKeyboard() {

        List<InlineKeyboardRow> rows = new ArrayList<>();
        InlineKeyboardRow currentRow = new InlineKeyboardRow();

        for (ExpenseCategory category : ExpenseCategory.values()) {

            currentRow.add(InlineKeyboardButton.builder()
                    .text(MessageFormatter.category(category))
                    .callbackData(CALLBACK_PREFIX + category.name())
                    .build());

            if (currentRow.size() == 2) {
                rows.add(currentRow);
                currentRow = new InlineKeyboardRow();
            }
        }

        if (!currentRow.isEmpty()) {
            rows.add(currentRow);
        }

        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }
}
