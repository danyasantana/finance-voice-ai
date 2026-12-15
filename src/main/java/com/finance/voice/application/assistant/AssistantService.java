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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Casos de uso do assistente: conversa, proposta de operação, confirmação,
 * cancelamento e histórico.
 *
 * <p>A IA nunca persiste uma transação diretamente: ela gera uma
 * {@link PendingAction} e só a confirmação explícita do usuário executa o
 * registro.</p>
 */
@Service
public class AssistantService {

    private static final String DEFAULT_REPLY = "Não consegui gerar uma resposta agora. Tente novamente.";
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AiChatPort aiChatPort;
    private final PendingActionRepository pendingActionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final PendingActionExecutor pendingActionExecutor;
    private final Duration pendingActionTtl;

    public AssistantService(
            AiChatPort aiChatPort,
            PendingActionRepository pendingActionRepository,
            ChatMessageRepository chatMessageRepository,
            PendingActionExecutor pendingActionExecutor,
            @Value("${app.assistant.pending-action-ttl:15m}") Duration pendingActionTtl) {
        this.aiChatPort = aiChatPort;
        this.pendingActionRepository = pendingActionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.pendingActionExecutor = pendingActionExecutor;
        this.pendingActionTtl = pendingActionTtl;
    }

    public ChatReplyView chat(String sessionId, String message) {
        LocalDateTime now = LocalDateTime.now();
        chatMessageRepository.save(ChatMessage.user(sessionId, message, now));

        AiChatReply aiReply = aiChatPort.reply(sessionId, message);

        PendingActionView pendingAction = null;
        String reply = normalize(aiReply.reply());

        if (aiReply.hasProposal()) {
            TransactionProposal proposal = aiReply.proposal();
            PendingAction action = PendingAction.propose(sessionId, proposal, now, pendingActionTtl);
            pendingActionRepository.save(action);
            pendingAction = PendingActionView.from(action);
            reply = proposalReply(proposal);
        }

        chatMessageRepository.save(ChatMessage.assistant(sessionId, reply, LocalDateTime.now()));
        return new ChatReplyView(reply, sessionId, pendingAction);
    }

    public ConfirmedActionView confirm(UUID actionId) {
        PendingAction action = require(actionId);
        LocalDateTime now = LocalDateTime.now();

        if (action.isExpired(now)) {
            pendingActionRepository.markStatusIfPending(actionId, PendingActionStatus.EXPIRED, now);
            throw new GoneException("Ação pendente expirada. Envie o comando novamente.");
        }
        if (!action.isPending()) {
            throw new ConflictException("Ação pendente já foi processada (status: " + action.status() + ")");
        }

        return pendingActionExecutor.confirm(actionId);
    }

    public void cancel(UUID actionId) {
        PendingAction action = require(actionId);
        LocalDateTime now = LocalDateTime.now();

        if (action.isExpired(now)) {
            pendingActionRepository.markStatusIfPending(actionId, PendingActionStatus.EXPIRED, now);
            throw new GoneException("Ação pendente expirada. Envie o comando novamente.");
        }
        if (!pendingActionRepository.markStatusIfPending(actionId, PendingActionStatus.CANCELLED, now)) {
            throw new ConflictException("Ação pendente já foi processada");
        }
    }

    public List<ChatMessageView> history(String sessionId) {
        return chatMessageRepository.findBySession(sessionId).stream()
                .map(ChatMessageView::from)
                .toList();
    }

    public void clearSession(String sessionId) {
        aiChatPort.clearSession(sessionId);
        chatMessageRepository.deleteBySession(sessionId);
        pendingActionRepository.cancelPendingBySession(sessionId, LocalDateTime.now());
    }

    private PendingAction require(UUID actionId) {
        return pendingActionRepository.findById(actionId)
                .orElseThrow(() -> new NotFoundException("Ação pendente não encontrada: " + actionId));
    }

    private String normalize(String reply) {
        return reply == null || reply.isBlank() ? DEFAULT_REPLY : reply.trim();
    }

    private String proposalReply(TransactionProposal proposal) {
        String kind = proposal.type() == TransactionType.INCOME ? "uma receita" : "uma despesa";
        String date = proposal.transactionDate() == null
                ? "hoje"
                : proposal.transactionDate().format(DAY_FORMAT);
        String description = proposal.description() == null || proposal.description().isBlank()
                ? ""
                : " (" + proposal.description().trim() + ")";

        return String.format(
                "Entendi %s de %s em %s para %s%s. Confirma o registro?",
                kind, formatMoney(proposal.amount()), proposal.categoryName(), date, description);
    }

    private String formatMoney(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(PT_BR).format(amount);
    }
}
