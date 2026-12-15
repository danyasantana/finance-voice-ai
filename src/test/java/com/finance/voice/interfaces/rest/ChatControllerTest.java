package com.finance.voice.interfaces.rest;

import com.finance.voice.application.assistant.AssistantService;
import com.finance.voice.application.assistant.ChatMessageView;
import com.finance.voice.application.assistant.ChatReplyView;
import com.finance.voice.application.assistant.ConfirmedActionView;
import com.finance.voice.application.assistant.PendingActionView;
import com.finance.voice.application.assistant.TransactionPreviewView;
import com.finance.voice.application.exception.GoneException;
import com.finance.voice.application.transaction.TransactionView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssistantService assistantService;

    private PendingActionView pendingAction(UUID id) {
        return new PendingActionView(
                id,
                "CREATE_TRANSACTION",
                "PENDING",
                LocalDateTime.of(2026, 8, 18, 12, 30),
                new TransactionPreviewView(
                        "EXPENSE", new BigDecimal("50.00"), "BRL", "Almoço",
                        "Alimentação", LocalDate.of(2026, 8, 18)));
    }

    @Test
    void shouldReplyWithPendingActionAndLegacyResponseAlias() throws Exception {
        UUID actionId = UUID.randomUUID();
        when(assistantService.chat("default", "gastei 50"))
                .thenReturn(new ChatReplyView(
                        "Confirma o registro?", "default", pendingAction(actionId)));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"gastei 50\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Confirma o registro?"))
                .andExpect(jsonPath("$.response").value("Confirma o registro?"))
                .andExpect(jsonPath("$.sessionId").value("default"))
                .andExpect(jsonPath("$.pendingActionId").value(actionId.toString()))
                .andExpect(jsonPath("$.pendingAction.id").value(actionId.toString()))
                .andExpect(jsonPath("$.pendingAction.status").value("PENDING"))
                .andExpect(jsonPath("$.pendingAction.preview.type").value("EXPENSE"))
                .andExpect(jsonPath("$.pendingAction.preview.amount").value(50.00))
                .andExpect(jsonPath("$.pendingAction.preview.categoryName").value("Alimentação"));
    }

    @Test
    void shouldReplyWithoutPendingAction() throws Exception {
        when(assistantService.chat("default", "qual meu saldo"))
                .thenReturn(new ChatReplyView("Seu saldo é R$ 100", "default", null));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"qual meu saldo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Seu saldo é R$ 100"))
                .andExpect(jsonPath("$.pendingAction").doesNotExist());
    }

    @Test
    void shouldRejectBlankMessage() throws Exception {
        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido"));
    }

    @Test
    void shouldReturnHistory() throws Exception {
        when(assistantService.history("default")).thenReturn(List.of(
                new ChatMessageView("m1", "user", "oi", LocalDateTime.of(2026, 8, 18, 12, 0))));

        mockMvc.perform(get("/api/v1/chat/history").param("sessionId", "default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("m1"))
                .andExpect(jsonPath("$[0].role").value("user"))
                .andExpect(jsonPath("$[0].content").value("oi"));
    }

    @Test
    void shouldConfirmPendingAction() throws Exception {
        UUID actionId = UUID.randomUUID();
        TransactionView executed = new TransactionView(
                "tx-1", "cat-1", "Alimentação", "EXPENSE", new BigDecimal("50.00"), "BRL",
                "Almoço", LocalDate.of(2026, 8, 18),
                LocalDateTime.of(2026, 8, 18, 12, 0), LocalDateTime.of(2026, 8, 18, 12, 0));
        when(assistantService.confirm(actionId))
                .thenReturn(new ConfirmedActionView(executed, "Transação registrada com sucesso"));

        mockMvc.perform(post("/api/v1/chat/actions/{id}/confirm", actionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transação registrada com sucesso"))
                .andExpect(jsonPath("$.executed.id").value("tx-1"))
                .andExpect(jsonPath("$.executed.categoryName").value("Alimentação"));
    }

    @Test
    void shouldMapExpiredActionToGone() throws Exception {
        UUID actionId = UUID.randomUUID();
        when(assistantService.confirm(actionId))
                .thenThrow(new GoneException("Ação pendente expirada. Envie o comando novamente."));

        mockMvc.perform(post("/api/v1/chat/actions/{id}/confirm", actionId))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.message").value("Recurso indisponível"))
                .andExpect(jsonPath("$.details")
                        .value("Ação pendente expirada. Envie o comando novamente."));
    }

    @Test
    void shouldCancelPendingAction() throws Exception {
        UUID actionId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/chat/actions/{id}/cancel", actionId))
                .andExpect(status().isNoContent());

        verify(assistantService).cancel(actionId);
    }

    @Test
    void shouldClearSession() throws Exception {
        mockMvc.perform(delete("/api/v1/chat/{sessionId}", "default"))
                .andExpect(status().isNoContent());

        verify(assistantService).clearSession("default");
    }
}
