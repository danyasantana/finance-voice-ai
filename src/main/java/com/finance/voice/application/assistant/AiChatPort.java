package com.finance.voice.application.assistant;

import com.finance.voice.domain.assistant.TransactionProposal;

/**
 * Porta de conversa com a IA. A implementação concreta vive na infraestrutura
 * (Ollama/Spring AI); a aplicação não conhece o provedor.
 */
public interface AiChatPort {

    AiChatReply reply(String sessionId, String message);

    void clearSession(String sessionId);
}
