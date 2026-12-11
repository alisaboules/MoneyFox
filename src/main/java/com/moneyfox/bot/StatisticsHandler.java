package com.moneyfox.bot;

import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

import com.moneyfox.expense.ExpenseStatistics;
import com.moneyfox.expense.ExpenseStatisticsService;

@Component
class StatisticsHandler {

    static final String CALLBACK_PREFIX = "stat:";

    private static final Logger logger = LoggerFactory.getLogger(StatisticsHandler.class);

    private final TelegramSender sender;
    private final ExpenseStatisticsService statisticsService;

    StatisticsHandler(TelegramSender sender, ExpenseStatisticsService statisticsService) {
        this.sender = sender;
        this.statisticsService = statisticsService;
    }

    void askPeriod(Long chatId) {
        sender.sendHtml(chatId, "За какой период показать статистику?", keyboard(null));
    }

    void show(Long chatId, Long telegramId, StatsPeriod period) {
        sender.sendHtml(chatId, buildText(telegramId, period), keyboard(period));
    }

    void onPeriodChosen(
            Long chatId,
            Long telegramId,
            Integer messageId,
            String periodName) {

        StatsPeriod period;

        try {
            period = StatsPeriod.valueOf(periodName);
        } catch (IllegalArgumentException exception) {
            logger.warn("Неизвестный период в callback: {}", periodName);
            return;
        }

        sender.editMessage(
                chatId,
                messageId,
                buildText(telegramId, period),
                keyboard(period));
    }

    private String buildText(Long telegramId, StatsPeriod period) {

        LocalDate today = LocalDate.now();

        ExpenseStatistics statistics = statisticsService.getStatistics(
                telegramId,
                period.start(today),
                period.end(today));

        return MessageFormatter.statistics(period, today, statistics);
    }

    private InlineKeyboardMarkup keyboard(StatsPeriod selected) {

        InlineKeyboardRow row = new InlineKeyboardRow();

        for (StatsPeriod period : StatsPeriod.values()) {
            String label = period == selected
                    ? "• " + period.getLabel()
                    : period.getLabel();

            row.add(InlineKeyboardButton.builder()
                    .text(label)
                    .callbackData(CALLBACK_PREFIX + period.name())
                    .build());
        }

        return InlineKeyboardMarkup.builder().keyboardRow(row).build();
    }
}
