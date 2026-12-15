package com.finance.voice.application.settings;

/**
 * Informações do modelo de IA em uso, sem expor configuração sensível.
 */
public record AiSettingsView(String provider, String chatModel, String embeddingModel) {
}
