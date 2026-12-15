package com.finance.voice.interfaces.rest;

import com.finance.voice.application.exception.NotFoundException;
import com.finance.voice.application.transaction.TransactionCommand;
import com.finance.voice.application.transaction.TransactionService;
import com.finance.voice.application.transaction.TransactionView;
import com.finance.voice.domain.shared.PageResult;
import com.finance.voice.domain.transaction.TransactionFilter;
import com.finance.voice.domain.transaction.TransactionType;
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
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionService transactionService;

    private TransactionView view(String description) {
        return new TransactionView(
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                "Alimentação",
                "EXPENSE",
                new BigDecimal("50.00"),
                "BRL",
                description,
                LocalDate.of(2024, 1, 10),
                LocalDateTime.of(2024, 1, 10, 12, 0),
                LocalDateTime.of(2024, 1, 10, 12, 0)
        );
    }

    @Test
    void shouldReturnPlainArrayWhenNotPaginated() throws Exception {
        when(transactionService.listAll(any(TransactionFilter.class))).thenReturn(List.of(view("Almoço")));

        mockMvc.perform(get("/api/v1/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].description").value("Almoço"))
                .andExpect(jsonPath("$[0].categoryName").value("Alimentação"))
                .andExpect(jsonPath("$[0].money.amount").value(50.00))
                .andExpect(jsonPath("$[0].money.currency").value("BRL"))
                .andExpect(jsonPath("$[0].transactionDate").value("2024-01-10"));
    }

    @Test
    void shouldApplyFiltersWhenListing() throws Exception {
        when(transactionService.listAll(any(TransactionFilter.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/transactions")
                        .param("from", "2024-01-01")
                        .param("to", "2024-01-31")
                        .param("type", "EXPENSE")
                        .param("categoryId", UUID.randomUUID().toString())
                        .param("q", "Almoço"))
                .andExpect(status().isOk());

        ArgumentCaptor<TransactionFilter> captor = ArgumentCaptor.forClass(TransactionFilter.class);
        verify(transactionService).listAll(captor.capture());

        TransactionFilter filter = captor.getValue();
        assertEquals(LocalDate.of(2024, 1, 1), filter.from());
        assertEquals(LocalDate.of(2024, 1, 31), filter.to());
        assertEquals(TransactionType.EXPENSE, filter.type());
        assertEquals("almoço", filter.query());
        assertEquals(TransactionType.EXPENSE, filter.type());
    }

    @Test
    void shouldReturnPageEnvelopeWhenPaginationIsRequested() throws Exception {
        TransactionView view = view("Almoço");
        when(transactionService.list(any(TransactionFilter.class), any(Integer.class), any(Integer.class)))
                .thenReturn(PageResult.of(List.of(view), 2, 5, 12));

        mockMvc.perform(get("/api/v1/transactions").param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].description").value("Almoço"))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void shouldUseDefaultSizeWhenOnlyPageIsGiven() throws Exception {
        when(transactionService.list(any(TransactionFilter.class), any(Integer.class), any(Integer.class)))
                .thenReturn(PageResult.of(List.of(), 1, TransactionService.DEFAULT_PAGE_SIZE, 0));

        mockMvc.perform(get("/api/v1/transactions").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(TransactionService.DEFAULT_PAGE_SIZE));
    }

    @Test
    void shouldRejectInvalidDate() throws Exception {
        mockMvc.perform(get("/api/v1/transactions").param("from", "10/01/2024"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Argumento inválido"));

        verifyNoInteractions(transactionService);
    }

    @Test
    void shouldRejectInvalidTypeFilter() throws Exception {
        mockMvc.perform(get("/api/v1/transactions").param("type", "INVALID"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
    }

    @Test
    void shouldRejectInvalidCategoryId() throws Exception {
        mockMvc.perform(get("/api/v1/transactions").param("categoryId", "not-a-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
    }

    @Test
    void shouldCreateTransaction() throws Exception {
        when(transactionService.create(any(TransactionCommand.class))).thenReturn(view("Almoço"));

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "EXPENSE",
                                  "amount": 50.00,
                                  "description": "Almoço",
                                  "categoryName": "Alimentação",
                                  "transactionDate": "2024-01-10"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Almoço"))
                .andExpect(jsonPath("$.categoryName").value("Alimentação"));
    }

    @Test
    void shouldRejectInvalidPayload() throws Exception {
        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type": "", "amount": 0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Erro de validação"));

        verify(transactionService, never()).create(any(TransactionCommand.class));
    }

    @Test
    void shouldRejectUnreadablePayload() throws Exception {
        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido"));
    }

    @Test
    void shouldFindTransactionById() throws Exception {
        TransactionView view = view("Almoço");
        when(transactionService.get(any())).thenReturn(view);

        mockMvc.perform(get("/api/v1/transactions/" + view.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(view.id()));
    }

    @Test
    void shouldReturnNotFoundForUnknownTransaction() throws Exception {
        when(transactionService.get(any())).thenThrow(new NotFoundException("Transação não encontrada"));

        mockMvc.perform(get("/api/v1/transactions/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldUpdateTransaction() throws Exception {
        TransactionView view = view("Almoço atualizado");
        when(transactionService.update(any(), any(TransactionCommand.class))).thenReturn(view);

        mockMvc.perform(put("/api/v1/transactions/" + view.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "EXPENSE",
                                  "amount": 50.00,
                                  "description": "Almoço atualizado",
                                  "categoryId": "%s"
                                }
                                """.formatted(view.categoryId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Almoço atualizado"));
    }

    @Test
    void shouldDeleteTransaction() throws Exception {
        mockMvc.perform(delete("/api/v1/transactions/" + UUID.randomUUID()))
                .andExpect(status().isNoContent());

        verify(transactionService).delete(any());
    }

    @Test
    void shouldMapCategoryNameToCommand() throws Exception {
        when(transactionService.create(any(TransactionCommand.class))).thenReturn(view("Almoço"));

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "EXPENSE",
                                  "amount": 50.00,
                                  "description": "Almoço",
                                  "categoryName": "Alimentação",
                                  "transactionDate": "2024-01-10"
                                }
                                """))
                .andExpect(status().isCreated());

        ArgumentCaptor<TransactionCommand> captor = ArgumentCaptor.forClass(TransactionCommand.class);
        verify(transactionService).create(captor.capture());

        TransactionCommand command = captor.getValue();
        assertEquals(TransactionType.EXPENSE, command.type());
        assertEquals("Alimentação", command.categoryName());
        assertNull(command.categoryId());
        assertEquals(LocalDate.of(2024, 1, 10), command.transactionDate());
    }
}
