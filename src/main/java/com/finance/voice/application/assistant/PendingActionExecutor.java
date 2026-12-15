package com.finance.voice.application.assistant;

import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.application.exception.GoneException;
import com.finance.voice.application.exception.NotFoundException;
import com.finance.voice.application.transaction.TransactionCommand;
import com.finance.voice.application.transaction.TransactionService;
import com.finance.voice.application.transaction.TransactionView;
import com.finance.voice.domain.assistant.PendingAction;
import com.finance.voice.domain.assistant.PendingActionRepository;
import com.finance.voice.domain.assistant.PendingActionStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Executa a ação pendente dentro de uma única transação, com lock pessimista.
 *
 * <p>Isso garante que duas confirmações concorrentes da mesma ação não registrem
 * a transação duas vezes.</p>
 */
@Service
public class PendingActionExecutor {

    private final PendingActionRepository pendingActionRepository;
    private final TransactionService transactionService;

    public PendingActionExecutor(
            PendingActionRepository pendingActionRepository,
            TransactionService transactionService) {
        this.pendingActionRepository = pendingActionRepository;
        this.transactionService = transactionService;
    }

    @Transactional
    public ConfirmedActionView confirm(UUID actionId) {
        PendingAction action = pendingActionRepository.findByIdForUpdate(actionId)
                .orElseThrow(() -> new NotFoundException("Ação pendente não encontrada: " + actionId));

        LocalDateTime now = LocalDateTime.now();

        if (action.isExpired(now)) {
            throw new GoneException("Ação pendente expirada. Envie o comando novamente.");
        }
        if (!action.isPending()) {
            throw new ConflictException("Ação pendente já foi processada (status: " + action.status() + ")");
        }

        TransactionView executed = transactionService.create(new TransactionCommand(
                action.proposal().type(),
                action.proposal().amount(),
                action.proposal().description(),
                null,
                action.proposal().categoryName(),
                action.proposal().transactionDate()));

        if (!pendingActionRepository.markStatusIfPending(actionId, PendingActionStatus.CONFIRMED, now)) {
            throw new ConflictException("Ação pendente já foi processada");
        }

        return new ConfirmedActionView(executed, "Transação registrada com sucesso");
    }
}
