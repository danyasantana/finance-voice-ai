package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.assistant.PendingActionView;

import java.time.LocalDateTime;
import java.util.UUID;

public record PendingActionResponse(
        UUID id,
        String type,
        String status,
        LocalDateTime expiresAt,
        TransactionPreviewResponse preview
) {

    public static PendingActionResponse from(PendingActionView view) {
        if (view == null) {
            return null;
        }
        return new PendingActionResponse(
                view.id(),
                view.type(),
                view.status(),
                view.expiresAt(),
                new TransactionPreviewResponse(
                        view.preview().type(),
                        view.preview().amount(),
                        view.preview().currency(),
                        view.preview().description(),
                        view.preview().categoryName(),
                        view.preview().transactionDate()
                )
        );
    }
}
