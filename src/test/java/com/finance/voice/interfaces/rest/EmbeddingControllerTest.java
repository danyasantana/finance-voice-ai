package com.finance.voice.interfaces.rest;

import com.finance.voice.application.embedding.SemanticSearchService;
import com.finance.voice.application.embedding.SemanticSearchView;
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

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmbeddingController.class)
class EmbeddingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SemanticSearchService semanticSearchService;

    private TransactionView transaction() {
        return new TransactionView(
                "tx-1", "cat-1", "Alimentação", "EXPENSE", new BigDecimal("50.00"), "BRL",
                "Almoço", LocalDate.of(2026, 8, 18),
                LocalDateTime.of(2026, 8, 18, 12, 0), LocalDateTime.of(2026, 8, 18, 12, 0));
    }

    @Test
    void shouldReturnSemanticSearchResults() throws Exception {
        when(semanticSearchService.search("almoço", 5))
                .thenReturn(List.of(new SemanticSearchView(transaction(), 0.87)));

        mockMvc.perform(post("/api/v1/embedding/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"almoço\",\"topK\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].score").value(0.87))
                .andExpect(jsonPath("$[0].transaction.id").value("tx-1"))
                .andExpect(jsonPath("$[0].transaction.categoryName").value("Alimentação"))
                .andExpect(jsonPath("$[0].transaction.money.amount").value(50.00));
    }

    @Test
    void shouldDefaultTopKWhenInvalid() throws Exception {
        when(semanticSearchService.search("almoço", 5)).thenReturn(List.of());

        mockMvc.perform(post("/api/v1/embedding/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"almoço\",\"topK\":0}"))
                .andExpect(status().isOk());

        verify(semanticSearchService).search("almoço", 5);
    }

    @Test
    void shouldCapTopK() throws Exception {
        when(semanticSearchService.search("almoço", 50)).thenReturn(List.of());

        mockMvc.perform(post("/api/v1/embedding/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"almoço\",\"topK\":1000}"))
                .andExpect(status().isOk());

        verify(semanticSearchService).search("almoço", 50);
    }
}
