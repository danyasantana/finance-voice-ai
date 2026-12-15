package com.finance.voice.application.assistant;

import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.application.exception.GoneException;
import com.finance.voice.application.exception.NotFoundException;
import com.finance.voice.domain.assistant.ChatMessage;
import com.finance.voice.domain.assistant.ChatMessageRepository;
import com.finance.voice.domain.assistant.PendingAction;
import com.finance.voice.domain.assistant.PendingActionRepository;
import com.finance.voice.domain.assistant.PendingActionStatus;
import com.finance.voice.domain.assistant.TransactionProposal;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantServiceTest {

    private static final String SESSION = "default";
    private static final Duration TTL = Duration.ofMinutes(15);

    @Mock
    private AiChatPort aiChatPort;

    @Mock
    private PendingActionRepository pendingActionRepository;

    @Mock
    private ChatMessageRepository chatMessageRepository;

    @Mock
    private PendingActionExecutor pendingActionExecutor;

    private AssistantService assistantService;

    @BeforeEach
    void setUp() {
        assistantService = new AssistantService(
                aiChatPort, pendingActionRepository, chatMessageRepository, pendingActionExecutor, TTL);
    }

    private TransactionProposal proposal() {
        return new TransactionProposal(
                TransactionType.EXPENSE,
                new BigDecimal("50.00"),
                "Almoço",
                "Alimentação",
                LocalDate.of(2026, 8, 18));
    }

    private PendingAction pendingAction(LocalDateTime now) {
        return PendingAction.propose(SESSION, proposal(), now, TTL);
    }

    @Test
    void shouldSaveUserMessageAndReply() {
        when(aiChatPort.reply(SESSION, "olá")).thenReturn(new AiChatReply("Oi!", null));

        ChatReplyView view = assistantService.chat(SESSION, "olá");

        assertEquals("Oi!", view.reply());
        assertEquals(SESSION, view.sessionId());
        assertNull(view.pendingAction());

        ArgumentCaptor<ChatMessage> messages = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageRepository, org.mockito.Mockito.times(2)).save(messages.capture());
        assertEquals("olá", messages.getAllValues().get(0).content());
        assertEquals("Oi!", messages.getAllValues().get(1).content());
    }

    @Test
    void shouldCreatePendingActionInsteadOfPersistingTransaction() {
        when(aiChatPort.reply(SESSION, "gastei 50 no almoço"))
                .thenReturn(new AiChatReply("Entendi", proposal()));
        when(pendingActionRepository.save(any(PendingAction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ChatReplyView view = assistantService.chat(SESSION, "gastei 50 no almoço");

        assertNotNull(view.pendingAction());
        assertEquals("PENDING", view.pendingAction().status());
        assertEquals("CREATE_TRANSACTION", view.pendingAction().type());
        assertEquals("EXPENSE", view.pendingAction().preview().type());
        assertEquals(new BigDecimal("50.00"), view.pendingAction().preview().amount());
        assertTrue(view.reply().contains("Confirma o registro?"));
        assertTrue(view.reply().contains("Alimentação"));

        verify(pendingActionRepository).save(any(PendingAction.class));
        verify(pendingActionExecutor, never()).confirm(any());
    }

    @Test
    void shouldUseDefaultReplyWhenAiReturnsBlank() {
        when(aiChatPort.reply(SESSION, "olá")).thenReturn(new AiChatReply("   ", null));

        ChatReplyView view = assistantService.chat(SESSION, "olá");

        assertEquals("Não consegui gerar uma resposta agora. Tente novamente.", view.reply());
    }

    @Test
    void shouldConfirmPendingAction() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        when(pendingActionRepository.findById(id)).thenReturn(Optional.of(pendingAction(now)));

        assistantService.confirm(id);

        verify(pendingActionExecutor).confirm(id);
    }

    @Test
    void shouldMarkExpiredActionAndThrowGone() {
        UUID id = UUID.randomUUID();
        PendingAction expired = pendingAction(LocalDateTime.now().minusHours(1));
        when(pendingActionRepository.findById(id)).thenReturn(Optional.of(expired));

        assertThrows(GoneException.class, () -> assistantService.confirm(id));

        verify(pendingActionRepository).markStatusIfPending(eq(id), eq(PendingActionStatus.EXPIRED), any());
        verify(pendingActionExecutor, never()).confirm(any());
    }

    @Test
    void shouldRejectAlreadyProcessedAction() {
        UUID id = UUID.randomUUID();
        PendingAction confirmed = new PendingAction(
                id, SESSION, pendingAction(LocalDateTime.now()).type(), PendingActionStatus.CONFIRMED,
                proposal(), LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now().plusMinutes(15));
        when(pendingActionRepository.findById(id)).thenReturn(Optional.of(confirmed));

        assertThrows(ConflictException.class, () -> assistantService.confirm(id));
    }

    @Test
    void shouldThrowNotFoundForUnknownAction() {
        UUID id = UUID.randomUUID();
        when(pendingActionRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> assistantService.confirm(id));
    }

    @Test
    void shouldCancelPendingAction() {
        UUID id = UUID.randomUUID();
        when(pendingActionRepository.findById(id)).thenReturn(Optional.of(pendingAction(LocalDateTime.now())));
        when(pendingActionRepository.markStatusIfPending(eq(id), eq(PendingActionStatus.CANCELLED), any()))
                .thenReturn(true);

        assistantService.cancel(id);

        verify(pendingActionRepository).markStatusIfPending(eq(id), eq(PendingActionStatus.CANCELLED), any());
    }

    @Test
    void shouldRejectCancelWhenActionWasAlreadyProcessed() {
        UUID id = UUID.randomUUID();
        when(pendingActionRepository.findById(id)).thenReturn(Optional.of(pendingAction(LocalDateTime.now())));
        when(pendingActionRepository.markStatusIfPending(eq(id), eq(PendingActionStatus.CANCELLED), any()))
                .thenReturn(false);

        assertThrows(ConflictException.class, () -> assistantService.cancel(id));
    }

    @Test
    void shouldReturnHistory() {
        when(chatMessageRepository.findBySession(SESSION))
                .thenReturn(List.of(ChatMessage.user(SESSION, "oi", LocalDateTime.now())));

        List<ChatMessageView> history = assistantService.history(SESSION);

        assertEquals(1, history.size());
        assertEquals("user", history.getFirst().role());
        assertEquals("oi", history.getFirst().content());
    }

    @Test
    void shouldClearSessionCompletely() {
        assistantService.clearSession(SESSION);

        verify(aiChatPort).clearSession(SESSION);
        verify(chatMessageRepository).deleteBySession(SESSION);
        verify(pendingActionRepository).cancelPendingBySession(eq(SESSION), any());
    }
}
