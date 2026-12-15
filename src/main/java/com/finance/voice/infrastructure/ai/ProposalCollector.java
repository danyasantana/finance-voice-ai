package com.finance.voice.infrastructure.ai;

import com.finance.voice.domain.assistant.TransactionProposal;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Coleta a proposta criada pela ferramenta de IA durante a chamada ao modelo.
 *
 * <p>A ferramenta recebe o {@code sessionId} via {@code ToolContext}; depois da
 * chamada, o adaptador drena a proposta e a aplicação a persiste como ação
 * pendente. Nada é gravado em nome do usuário sem confirmação.</p>
 */
@Component
public class ProposalCollector {

    private final Map<String, TransactionProposal> proposals = new ConcurrentHashMap<>();

    public void begin(String sessionId) {
        proposals.remove(sessionId);
    }

    public void capture(String sessionId, TransactionProposal proposal) {
        if (sessionId != null) {
            proposals.put(sessionId, proposal);
        }
    }

    public Optional<TransactionProposal> drain(String sessionId) {
        return Optional.ofNullable(proposals.remove(sessionId));
    }

    public void discard(String sessionId) {
        proposals.remove(sessionId);
    }
}
