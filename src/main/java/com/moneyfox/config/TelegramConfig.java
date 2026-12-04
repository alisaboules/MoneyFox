package com.moneyfox.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import com.moneyfox.bot.MoneyFoxBot;

@Configuration
public class TelegramConfig {

    @Bean(destroyMethod = "close")
    public TelegramBotsLongPollingApplication telegramApplication(
            MoneyFoxBot bot,
            @Value("${telegram.token}") String token) throws TelegramApiException {
        TelegramBotsLongPollingApplication application = new TelegramBotsLongPollingApplication();
        application.registerBot(token, bot);
        return application;
    }
}