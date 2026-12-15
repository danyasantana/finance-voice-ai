package com.finance.voice.interfaces.rest.dto;

/**
 * Entrada de comando de voz. {@code sessionId} é opcional: sem ele, o backend
 * cria uma sessão própria para a interação.
 */
public record VoiceRequest(String text, String sessionId) {

    public VoiceRequest {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text must not be blank");
        }
        if (sessionId != null) {
            sessionId = sessionId.isBlank() ? null : sessionId.trim();
        }
    }
}
