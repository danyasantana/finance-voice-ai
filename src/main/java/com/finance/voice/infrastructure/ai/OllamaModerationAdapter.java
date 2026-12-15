package com.finance.voice.infrastructure.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finance.voice.application.moderation.ModerationPort;
import com.finance.voice.application.moderation.ModerationVerdict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Moderação explícita usando o modelo local do Ollama.
 *
 * <p>Não é aplicada automaticamente ao chat nem à voz; a interface decide
 * quando chamar o endpoint de moderação.</p>
 */
@Service
public class OllamaModerationAdapter implements ModerationPort {

    private static final Logger log = LoggerFactory.getLogger(OllamaModerationAdapter.class);
    private static final String REASON_PARSE_FAILURE = "Não foi possível interpretar a resposta da moderação";

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    public OllamaModerationAdapter(ChatClient.Builder chatClientBuilder, ObjectMapper objectMapper) {
        this.chatClient = chatClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    @Override
    public ModerationVerdict moderate(String content) {
        log.debug("Moderating content ({} chars)", content == null ? 0 : content.length());

        String prompt = String.format("""
                Analise o seguinte conteúdo e retorne um JSON com:
                - "approved": true se o conteúdo for apropriado, false caso contrário
                - "reason": motivo da rejeição (se aplicável)
                - "categories": lista de categorias de violação detectadas (se houver)

                Categorias possíveis: hate, harassment, violence, self-harm, sexual, spam

                Conteúdo para analisar: "%s"

                Responda APENAS com o JSON, sem texto adicional.
                """, content);

        String response = chatClient.prompt()
                .user(prompt)
                .call()
                .content();

        return parse(response);
    }

    private ModerationVerdict parse(String response) {
        try {
            JsonNode root = objectMapper.readTree(stripCodeFence(response));
            boolean approved = root.path("approved").asBoolean(false);
            String reason = textOrNull(root.path("reason"));

            List<String> categories = new ArrayList<>();
            JsonNode categoriesNode = root.path("categories");
            if (categoriesNode.isArray()) {
                categoriesNode.forEach(node -> {
                    if (node.isTextual() && !node.asText().isBlank()) {
                        categories.add(node.asText().trim());
                    }
                });
            }

            return new ModerationVerdict(approved, reason, categories);
        } catch (Exception e) {
            log.error("Error parsing moderation response: {}", response, e);
            return new ModerationVerdict(false, REASON_PARSE_FAILURE, List.of());
        }
    }

    private String stripCodeFence(String response) {
        if (response == null) {
            return "";
        }
        String trimmed = response.trim();
        if (trimmed.startsWith("```")) {
            int firstLineEnd = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstLineEnd >= 0 && lastFence > firstLineEnd) {
                return trimmed.substring(firstLineEnd + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private String textOrNull(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) {
            return null;
        }
        String value = node.asText();
        return value.isBlank() ? null : value.trim();
    }
}
