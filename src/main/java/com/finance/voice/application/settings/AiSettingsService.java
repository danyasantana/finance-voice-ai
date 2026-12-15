package com.finance.voice.application.settings;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Expõe qual provedor e quais modelos locais estão ativos.
 */
@Service
public class AiSettingsService {

    private final String chatModel;
    private final String embeddingModel;

    public AiSettingsService(
            @Value("${spring.ai.ollama.chat.options.model:llama3.2}") String chatModel,
            @Value("${spring.ai.ollama.embedding.options.model:nomic-embed-text}") String embeddingModel) {
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
    }

    public AiSettingsView current() {
        return new AiSettingsView("ollama", chatModel, embeddingModel);
    }
}
