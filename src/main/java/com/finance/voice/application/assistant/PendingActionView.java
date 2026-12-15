package com.finance.voice.application.assistant;

import com.finance.voice.domain.assistant.PendingAction;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Ação pendente exposta para a borda HTTP.
 */
public record PendingActionView(
        UUID id,
        String type,
        String status,
        LocalDateTime expiresAt,
        TransactionPreviewView preview
) {

    public static PendingActionView from(PendingAction action) {
        return new PendingActionView(
                action.id(),
                action.type().name(),
                action.status().name(),
                action.expiresAt(),
                TransactionPreviewView.from(action.proposal())
        );
    }
}
