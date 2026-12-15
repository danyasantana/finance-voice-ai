package com.finance.voice.domain.assistant;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Mensagem persistida do histórico de conversa.
 */
public record ChatMessage(
        UUID id,
        String sessionId,
        ChatRole role,
        String content,
        LocalDateTime createdAt
) {

    public ChatMessage {
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("Sessão da mensagem é obrigatória");
        }
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Conteúdo da mensagem é obrigatório");
        }
    }

    public static ChatMessage user(String sessionId, String content, LocalDateTime createdAt) {
        return new ChatMessage(UUID.randomUUID(), sessionId, ChatRole.USER, content, createdAt);
    }

    public static ChatMessage assistant(String sessionId, String content, LocalDateTime createdAt) {
        return new ChatMessage(UUID.randomUUID(), sessionId, ChatRole.ASSISTANT, content, createdAt);
    }
}
