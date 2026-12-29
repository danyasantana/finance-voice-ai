package com.finance.voice.infrastructure.ai;

import com.finance.voice.application.assistant.AiChatPort;
import com.finance.voice.application.assistant.AiChatReply;
import com.finance.voice.infrastructure.ai.tools.FinancialTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Adaptador de conversa com o Ollama via Spring AI.
 */
@Service
public class ChatService implements AiChatPort {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private static final String SYSTEM_PROMPT = """
            Você é o assistente financeiro do Finance Voice AI. Responda em português do Brasil,
            de forma curta e objetiva.

            Regras obrigatórias:
            - Para registrar uma receita ou despesa, use a ferramenta proposeTransaction.
            - NUNCA diga que uma transação foi registrada antes da confirmação do usuário.
              A ferramenta apenas propõe a operação; quem executa é o usuário, confirmando.
            - Depois de chamar proposeTransaction, peça a confirmação de forma clara.
            - Para consultas (saldo, listagem, resumo mensal), use as ferramentas de consulta.
            - Não invente valores, categorias ou transações inexistentes.
            """;

    private static final int MAX_SESSIONS = 200;

    private final ChatClient chatClient;
    private final ProposalCollector proposalCollector;
    private final Map<String, MessageWindowChatMemory> chatMemories =
            Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, MessageWindowChatMemory> eldest) {
                    return size() > MAX_SESSIONS;
                }
            });

    public ChatService(
            ChatClient.Builder chatClientBuilder,
            FinancialTools financialTools,
            ProposalCollector proposalCollector) {
        this.chatClient = chatClientBuilder
                .defaultTools(financialTools)
                .build();
        this.proposalCollector = proposalCollector;
    }

    @Override
    public AiChatReply reply(String sessionId, String message) {
        log.debug("Processing chat message for session {}", sessionId);

        MessageWindowChatMemory chatMemory = chatMemories.computeIfAbsent(sessionId,
                key -> MessageWindowChatMemory.builder()
                        .chatMemoryRepository(new InMemoryChatMemoryRepository())
                        .maxMessages(10)
                        .build());

        MessageChatMemoryAdvisor advisor = MessageChatMemoryAdvisor.builder(chatMemory)
                .conversationId(sessionId)
                .build();

        proposalCollector.begin(sessionId);
        try {
            String response = chatClient.prompt()
                    .system(systemPrompt())
                    .advisors(advisor)
                    .toolContext(Map.of("sessionId", sessionId))
                    .user(message)
                    .call()
                    .content();

            log.debug("Chat response ready for session {} ({} chars)",
                    sessionId, response == null ? 0 : response.length());

            if (proposalCollector.hasMultiple(sessionId)) {
                proposalCollector.discard(sessionId);
                return new AiChatReply(
                        "Identifiquei mais de uma operação na mesma mensagem. " +
                        "Por segurança, registre uma operação por vez. " +
                        "Qual delas você quer registrar primeiro?",
                        null);
            }

            return new AiChatReply(response, proposalCollector.drain(sessionId).orElse(null));
        } finally {
            proposalCollector.discard(sessionId);
        }
    }

    private String systemPrompt() {
        return SYSTEM_PROMPT + """

                Data de hoje: %s. Use essa data como referência para "hoje", "ontem"
                e demais datas relativas. Nunca invente uma data fora do que o usuário
                informou ou do que a data atual permite deduzir.
                """.formatted(LocalDate.now());
    }

    @Override
    public void clearSession(String sessionId) {
        chatMemories.remove(sessionId);
        log.info("Chat session cleared: {}", sessionId);
    }
}
