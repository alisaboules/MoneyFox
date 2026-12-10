package com.moneyfox.bot;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

@Component
class ConversationStore {

    private final Map<Long, Conversation> conversations = new ConcurrentHashMap<>();

    Conversation get(Long telegramId) {
        return conversations.get(telegramId);
    }

    Conversation start(Long telegramId, Conversation.Step step) {
        Conversation conversation = new Conversation(step);
        conversations.put(telegramId, conversation);
        return conversation;
    }

    void put(Long telegramId, Conversation conversation) {
        conversations.put(telegramId, conversation);
    }

    void clear(Long telegramId) {
        conversations.remove(telegramId);
    }

    boolean take(Long telegramId, Conversation conversation) {
        return conversations.remove(telegramId, conversation);
    }
}
