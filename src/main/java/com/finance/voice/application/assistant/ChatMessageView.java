package com.finance.voice.application.assistant;

import com.finance.voice.domain.assistant.ChatMessage;

import java.time.LocalDateTime;

/**
 * Mensagem do histórico de conversa.
 */
public record ChatMessageView(
        String id,
        String role,
        String content,
        LocalDateTime createdAt
) {

    public static ChatMessageView from(ChatMessage message) {
        return new ChatMessageView(
                message.id().toString(),
                message.role().getCode(),
                message.content(),
                message.createdAt()
        );
    }
}
