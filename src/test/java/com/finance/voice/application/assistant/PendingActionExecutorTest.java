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
import com.finance.voice.domain.assistant.TransactionProposal;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PendingActionExecutorTest {

    private static final String SESSION = "default";

    @Mock
    private PendingActionRepository pendingActionRepository;

    @Mock
    private TransactionService transactionService;

    @InjectMocks
    private PendingActionExecutor executor;

    private TransactionProposal proposal() {
        return new TransactionProposal(
                TransactionType.EXPENSE, new BigDecimal("50.00"), "Almoço", "Alimentação",
                LocalDate.of(2026, 8, 18));
    }

    private PendingAction pending(LocalDateTime now) {
        return PendingAction.propose(SESSION, proposal(), now, Duration.ofMinutes(15));
    }

    private TransactionView view() {
        return new TransactionView("tx-1", "cat-1", "Alimentação", "EXPENSE",
                new BigDecimal("50.00"), "BRL", "Almoço",
                LocalDate.of(2026, 8, 18), LocalDateTime.now(), LocalDateTime.now());
    }

    @Test
    void shouldCreateTransactionAndMarkActionConfirmed() {
        UUID id = UUID.randomUUID();
        when(pendingActionRepository.findByIdForUpdate(id))
                .thenReturn(Optional.of(pending(LocalDateTime.now())));
        when(transactionService.create(any(TransactionCommand.class))).thenReturn(view());
        when(pendingActionRepository.markStatusIfPending(eq(id), eq(PendingActionStatus.CONFIRMED), any()))
                .thenReturn(true);

        ConfirmedActionView result = executor.confirm(id);

        assertEquals("Transação registrada com sucesso", result.message());
        assertEquals("tx-1", result.executed().id());

        ArgumentCaptor<TransactionCommand> command = ArgumentCaptor.forClass(TransactionCommand.class);
        verify(transactionService).create(command.capture());
        assertEquals(TransactionType.EXPENSE, command.getValue().type());
        assertEquals(new BigDecimal("50.00"), command.getValue().amount());
        assertEquals("Alimentação", command.getValue().categoryName());
        assertEquals(null, command.getValue().categoryId());
    }

    @Test
    void shouldRejectExpiredActionWithoutCreatingTransaction() {
        UUID id = UUID.randomUUID();
        when(pendingActionRepository.findByIdForUpdate(id))
                .thenReturn(Optional.of(pending(LocalDateTime.now().minusHours(1))));

        assertThrows(GoneException.class, () -> executor.confirm(id));

        verify(transactionService, never()).create(any());
    }

    @Test
    void shouldRejectActionAlreadyProcessed() {
        UUID id = UUID.randomUUID();
        PendingAction confirmed = new PendingAction(
                id, SESSION, com.finance.voice.domain.assistant.PendingActionType.CREATE_TRANSACTION,
                PendingActionStatus.CONFIRMED, proposal(),
                LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now().plusMinutes(15));
        when(pendingActionRepository.findByIdForUpdate(id)).thenReturn(Optional.of(confirmed));

        assertThrows(ConflictException.class, () -> executor.confirm(id));

        verify(transactionService, never()).create(any());
    }

    @Test
    void shouldThrowNotFoundWhenActionDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(pendingActionRepository.findByIdForUpdate(id)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> executor.confirm(id));
    }

    @Test
    void shouldRollbackWhenStatusUpdateLosesRace() {
        UUID id = UUID.randomUUID();
        when(pendingActionRepository.findByIdForUpdate(id))
                .thenReturn(Optional.of(pending(LocalDateTime.now())));
        when(transactionService.create(any(TransactionCommand.class))).thenReturn(view());
        when(pendingActionRepository.markStatusIfPending(eq(id), eq(PendingActionStatus.CONFIRMED), any()))
                .thenReturn(false);

        assertThrows(ConflictException.class, () -> executor.confirm(id));
    }
}
