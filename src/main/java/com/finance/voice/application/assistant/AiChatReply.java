package com.finance.voice.application.assistant;

import com.finance.voice.domain.assistant.TransactionProposal;

/**
 * Resposta da IA. {@code proposal} só vem preenchida quando o modelo interpretou
 * uma operação financeira; ela ainda não foi persistida.
 */
public record AiChatReply(String reply, TransactionProposal proposal) {

    public boolean hasProposal() {
        return proposal != null;
    }
}
