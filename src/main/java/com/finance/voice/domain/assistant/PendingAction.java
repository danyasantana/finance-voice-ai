package com.finance.voice.domain.assistant;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Operação interpretada pela IA aguardando confirmação do usuário.
 */
public record PendingAction(
        UUID id,
        String sessionId,
        PendingActionType type,
        PendingActionStatus status,
        TransactionProposal proposal,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime expiresAt
) {

    public static PendingAction propose(
            String sessionId, TransactionProposal proposal, LocalDateTime now, Duration ttl) {
        return new PendingAction(
                UUID.randomUUID(),
                sessionId,
                PendingActionType.CREATE_TRANSACTION,
                PendingActionStatus.PENDING,
                proposal,
                now,
                now,
                now.plus(ttl)
        );
    }

    public boolean isPending() {
        return status == PendingActionStatus.PENDING;
    }

    public boolean isExpired(LocalDateTime now) {
        return !now.isBefore(expiresAt);
    }
}
