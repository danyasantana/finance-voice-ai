package com.finance.voice.domain.assistant;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface PendingActionRepository {

    PendingAction save(PendingAction action);

    Optional<PendingAction> findById(UUID id);

    /**
     * Busca com lock de escrita; exige transação ativa. Usado na confirmação para
     * impedir que a mesma ação seja executada duas vezes.
     */
    Optional<PendingAction> findByIdForUpdate(UUID id);

    /**
     * Atualiza o status apenas se a ação ainda estiver PENDING.
     *
     * @return {@code true} se a linha foi atualizada
     */
    boolean markStatusIfPending(UUID id, PendingActionStatus status, LocalDateTime updatedAt);

    void cancelPendingBySession(String sessionId, LocalDateTime updatedAt);
}
