package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.assistant.ChatReplyView;

import java.util.UUID;

/**
 * Resposta do chat.
 *
 * <p>{@code response} é um alias temporário de {@code reply} para manter a SPA
 * vanilla funcionando até o cutover para o Angular. Será removido ao final da
 * migração.</p>
 */
public record ChatResponse(
        String reply,
        String response,
        String sessionId,
        UUID pendingActionId,
        PendingActionResponse pendingAction
) {

    public static ChatResponse from(ChatReplyView view) {
        return new ChatResponse(
                view.reply(),
                view.reply(),
                view.sessionId(),
                view.pendingAction() == null ? null : view.pendingAction().id(),
                PendingActionResponse.from(view.pendingAction())
        );
    }
}
