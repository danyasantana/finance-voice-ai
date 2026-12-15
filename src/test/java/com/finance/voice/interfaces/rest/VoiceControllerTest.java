package com.finance.voice.interfaces.rest;

import com.finance.voice.application.assistant.AssistantService;
import com.finance.voice.application.assistant.ChatReplyView;
import com.finance.voice.application.assistant.PendingActionView;
import com.finance.voice.application.assistant.TransactionPreviewView;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VoiceController.class)
class VoiceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssistantService assistantService;

    private PendingActionView pendingAction(UUID actionId) {
        return new PendingActionView(
                actionId, "CREATE_TRANSACTION", "PENDING",
                LocalDateTime.of(2026, 8, 18, 12, 30),
                new TransactionPreviewView("EXPENSE", new BigDecimal("50.00"), "BRL",
                        "Almoço", "Alimentação", LocalDate.of(2026, 8, 18)));
    }

    @Test
    void shouldReturnPendingActionAndSession() throws Exception {
        UUID actionId = UUID.randomUUID();
        when(assistantService.chat(anyString(), anyString()))
                .thenReturn(new ChatReplyView(
                        "Confirma o registro?", "voz-1", pendingAction(actionId)));

        mockMvc.perform(post("/api/v1/voice/command")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"gastei 50\",\"sessionId\":\"voz-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Confirma o registro?"))
                .andExpect(jsonPath("$.sessionId").value("voz-1"))
                .andExpect(jsonPath("$.pendingAction.id").value(actionId.toString()))
                .andExpect(jsonPath("$.pendingAction.preview.amount").value(50.00));
    }

    @Test
    void shouldGenerateSessionWhenOmitted() throws Exception {
        when(assistantService.chat(anyString(), anyString()))
                .thenReturn(new ChatReplyView("Oi!", "ignored", null));

        mockMvc.perform(post("/api/v1/voice/command")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"olá\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(org.hamcrest.Matchers.startsWith("voice-")));

        ArgumentCaptor<String> sessionId = ArgumentCaptor.forClass(String.class);
        verify(assistantService).chat(sessionId.capture(), org.mockito.ArgumentMatchers.eq("olá"));
        assertTrue(sessionId.getValue().startsWith("voice-"));
    }

    @Test
    void shouldRejectBlankText() throws Exception {
        mockMvc.perform(post("/api/v1/voice/command")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido"));
    }
}
