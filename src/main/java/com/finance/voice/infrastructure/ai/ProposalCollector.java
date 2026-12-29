package com.finance.voice.infrastructure.ai;

import com.finance.voice.domain.assistant.TransactionProposal;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Coleta a proposta criada pela ferramenta de IA durante a chamada ao modelo.
 *
 * <p>A ferramenta recebe o {@code sessionId} via {@code ToolContext}; depois da
 * chamada, o adaptador drena a proposta e a aplicação a persiste como ação
 * pendente. Nada é gravado em nome do usuário sem confirmação.</p>
 *
 * <p>Apenas uma proposta por turno é aceita. Se o modelo propor mais de uma
 * operação na mesma mensagem, a aplicação descarta todas e pede que o usuário
 * registre uma operação por vez (evita perder operações silenciosamente).</p>
 */
@Component
public class ProposalCollector {

    private final Map<String, List<TransactionProposal>> proposals = new ConcurrentHashMap<>();

    public void begin(String sessionId) {
        if (sessionId != null) {
            proposals.remove(sessionId);
        }
    }

    public void capture(String sessionId, TransactionProposal proposal) {
        if (sessionId == null || proposal == null) {
            return;
        }
        proposals.compute(sessionId, (key, current) -> {
            List<TransactionProposal> updated = current == null
                    ? new ArrayList<>()
                    : new ArrayList<>(current);
            updated.add(proposal);
            return List.copyOf(updated);
        });
    }

    public Optional<TransactionProposal> drain(String sessionId) {
        if (sessionId == null) {
            return Optional.empty();
        }
        List<TransactionProposal> captured = proposals.remove(sessionId);
        if (captured == null || captured.size() != 1) {
            return Optional.empty();
        }
        return Optional.of(captured.getFirst());
    }

    public boolean hasMultiple(String sessionId) {
        List<TransactionProposal> captured = proposals.get(sessionId);
        return captured != null && captured.size() > 1;
    }

    public void discard(String sessionId) {
        if (sessionId != null) {
            proposals.remove(sessionId);
        }
    }
}
