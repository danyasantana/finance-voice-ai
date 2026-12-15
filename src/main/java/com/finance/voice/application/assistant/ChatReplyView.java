package com.finance.voice.application.assistant;

/**
 * Resposta do chat: texto, sessão e, quando houver, a ação pendente de confirmação.
 */
public record ChatReplyView(
        String reply,
        String sessionId,
        PendingActionView pendingAction
) {
}
