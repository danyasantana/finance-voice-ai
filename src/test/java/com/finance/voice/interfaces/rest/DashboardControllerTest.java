package com.finance.voice.interfaces.rest;

import com.finance.voice.application.dashboard.CategoryExpenseView;
import com.finance.voice.application.dashboard.DashboardService;
import com.finance.voice.application.dashboard.DashboardView;
import com.finance.voice.application.dashboard.MonthlyEvolutionView;
import com.finance.voice.application.transaction.TransactionView;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardController.class)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    private DashboardView view(String month) {
        TransactionView transaction = new TransactionView(
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                "Alimentação",
                "EXPENSE",
                new BigDecimal("50.00"),
                "BRL",
                "Almoço",
                LocalDate.of(2026, 12, 10),
                LocalDateTime.of(2026, 12, 10, 12, 0),
                LocalDateTime.of(2026, 12, 10, 12, 0)
        );

        return new DashboardView(
                month,
                new BigDecimal("5000.00"),
                new BigDecimal("3760.00"),
                new BigDecimal("1240.00"),
                List.of(new CategoryExpenseView(
                        UUID.randomUUID().toString(), "Alimentação",
                        new BigDecimal("820.00"), new BigDecimal("21.81"))),
                List.of(new MonthlyEvolutionView(
                        "2026-12", new BigDecimal("5000.00"),
                        new BigDecimal("3760.00"), new BigDecimal("1240.00"))),
                List.of(transaction)
        );
    }

    @Test
    void shouldReturnSummaryForRequestedMonth() throws Exception {
        when(dashboardService.summary(YearMonth.of(2026, 12))).thenReturn(view("2026-12"));

        mockMvc.perform(get("/api/v1/dashboard/summary").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-12"))
                .andExpect(jsonPath("$.totalIncome").value(5000.00))
                .andExpect(jsonPath("$.totalExpense").value(3760.00))
                .andExpect(jsonPath("$.balance").value(1240.00))
                .andExpect(jsonPath("$.expensesByCategory[0].categoryName").value("Alimentação"))
                .andExpect(jsonPath("$.expensesByCategory[0].percentage").value(21.81))
                .andExpect(jsonPath("$.monthlyEvolution[0].month").value("2026-12"))
                .andExpect(jsonPath("$.recentTransactions[0].money.amount").value(50.00))
                .andExpect(jsonPath("$.recentTransactions[0].money.currency").value("BRL"));
    }

    @Test
    void shouldUseCurrentMonthWhenMonthIsOmitted() throws Exception {
        YearMonth before = YearMonth.now();
        when(dashboardService.summary(any(YearMonth.class))).thenReturn(view(before.toString()));

        mockMvc.perform(get("/api/v1/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value(before.toString()));

        ArgumentCaptor<YearMonth> captor = ArgumentCaptor.forClass(YearMonth.class);
        verify(dashboardService).summary(captor.capture());
        YearMonth after = YearMonth.now();
        assertTrue(captor.getValue().equals(before) || captor.getValue().equals(after));
    }

    @Test
    void shouldRejectInvalidMonth() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary").param("month", "2026-13"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Argumento inválido"))
                .andExpect(jsonPath("$.details").value(
                        "Mês inválido em 'month': 2026-13 (use AAAA-MM)"));
    }

    @Test
    void shouldRejectMalformedMonth() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary").param("month", "12/2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Argumento inválido"));
    }

    @Test
    void shouldParseMonthWithSurroundingSpaces() throws Exception {
        when(dashboardService.summary(YearMonth.of(2026, 1))).thenReturn(view("2026-01"));

        mockMvc.perform(get("/api/v1/dashboard/summary").param("month", " 2026-01 "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-01"));
    }
}
