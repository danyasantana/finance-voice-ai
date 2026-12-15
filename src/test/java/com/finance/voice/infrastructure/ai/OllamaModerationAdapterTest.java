package com.finance.voice.infrastructure.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finance.voice.application.moderation.ModerationVerdict;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OllamaModerationAdapterTest {

    @Mock
    private ChatClient.Builder chatClientBuilder;

    @Mock
    private ChatClient chatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec responseSpec;

    private OllamaModerationAdapter adapter;

    @BeforeEach
    void setUp() {
        when(chatClientBuilder.build()).thenReturn(chatClient);
        adapter = new OllamaModerationAdapter(chatClientBuilder, new ObjectMapper());
    }

    private void mockModerationChain(String response) {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
        when(responseSpec.content()).thenReturn(response);
    }

    @Test
    void shouldApproveAppropriateContent() {
        mockModerationChain("{\"approved\": true, \"reason\": \"\", \"categories\": []}");

        ModerationVerdict verdict = adapter.moderate("Olá, tudo bem?");

        assertTrue(verdict.approved());
        assertNull(verdict.reason());
        assertTrue(verdict.categories().isEmpty());
    }

    @Test
    void shouldRejectInappropriateContentWithCategories() {
        mockModerationChain("{\"approved\": false, \"reason\": \"Conteúdo inadequado\", \"categories\": [\"hate\", \"harassment\"]}");

        ModerationVerdict verdict = adapter.moderate("Mensagem de ódio");

        assertFalse(verdict.approved());
        assertEquals("Conteúdo inadequado", verdict.reason());
        assertEquals(List.of("hate", "harassment"), verdict.categories());
    }

    @Test
    void shouldAcceptJsonInsideCodeFence() {
        mockModerationChain("```json\n{\"approved\": false, \"reason\": \"Spam\", \"categories\": [\"spam\"]}\n```");

        ModerationVerdict verdict = adapter.moderate("Mensagem de spam");

        assertFalse(verdict.approved());
        assertEquals(List.of("spam"), verdict.categories());
    }

    @Test
    void shouldRejectWhenResponseIsUnparseable() {
        mockModerationChain("Resposta inválida");

        ModerationVerdict verdict = adapter.moderate("Teste");

        assertFalse(verdict.approved());
        assertEquals("Não foi possível interpretar a resposta da moderação", verdict.reason());
        assertTrue(verdict.categories().isEmpty());
    }
}
