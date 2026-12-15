package com.finance.voice.interfaces.rest;

import com.finance.voice.application.report.CategoryReportView;
import com.finance.voice.application.report.MonthlyReportView;
import com.finance.voice.application.report.ReportService;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    private MonthlyReportView monthlyView(LocalDate from, LocalDate to) {
        return new MonthlyReportView(from, to,
                new BigDecimal("3000.00"), new BigDecimal("1000.00"), new BigDecimal("2000.00"),
                List.of(
                        new MonthlyReportView.Month("2026-01",
                                new BigDecimal("1000.00"), new BigDecimal("400.00"), new BigDecimal("600.00")),
                        new MonthlyReportView.Month("2026-02",
                                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO),
                        new MonthlyReportView.Month("2026-03",
                                new BigDecimal("2000.00"), new BigDecimal("600.00"), new BigDecimal("1400.00"))
                ));
    }

    private CategoryReportView categoryView(LocalDate from, LocalDate to, String type) {
        return new CategoryReportView(from, to, type, new BigDecimal("1000.00"),
                List.of(new CategoryReportView.Category(
                        UUID.randomUUID().toString(), "Moradia",
                        new BigDecimal("750.00"), new BigDecimal("75.00"), 3)));
    }

    @Test
    void shouldReturnMonthlyReportForRequestedPeriod() throws Exception {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 3, 31);
        when(reportService.monthly(from, to)).thenReturn(monthlyView(from, to));

        mockMvc.perform(get("/api/v1/reports/monthly")
                        .param("from", "2026-01-01")
                        .param("to", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-01-01"))
                .andExpect(jsonPath("$.to").value("2026-03-31"))
                .andExpect(jsonPath("$.totalIncome").value(3000.00))
                .andExpect(jsonPath("$.totalExpense").value(1000.00))
                .andExpect(jsonPath("$.totalBalance").value(2000.00))
                .andExpect(jsonPath("$.months.length()").value(3))
                .andExpect(jsonPath("$.months[0].month").value("2026-01"))
                .andExpect(jsonPath("$.months[0].balance").value(600.00));
    }

    @Test
    void shouldDefaultMonthlyPeriodToLastSixMonths() throws Exception {
        when(reportService.monthly(any(LocalDate.class), any(LocalDate.class)))
                .thenAnswer(invocation -> monthlyView(
                        invocation.getArgument(0), invocation.getArgument(1)));

        LocalDate before = LocalDate.now();
        mockMvc.perform(get("/api/v1/reports/monthly"))
                .andExpect(status().isOk());
        LocalDate after = LocalDate.now();

        ArgumentCaptor<LocalDate> from = ArgumentCaptor.forClass(LocalDate.class);
        ArgumentCaptor<LocalDate> to = ArgumentCaptor.forClass(LocalDate.class);
        verify(reportService).monthly(from.capture(), to.capture());

        assertTrue(to.getValue().equals(before) || to.getValue().equals(after));
        assertEquals(YearMonth.from(to.getValue()).minusMonths(5).atDay(1), from.getValue());
    }

    @Test
    void shouldReturnCategoryReportDefaultingToExpense() throws Exception {
        LocalDate from = LocalDate.of(2026, 8, 1);
        LocalDate to = LocalDate.of(2026, 8, 31);
        when(reportService.byCategory(from, to, TransactionType.EXPENSE))
                .thenReturn(categoryView(from, to, "EXPENSE"));

        mockMvc.perform(get("/api/v1/reports/by-category")
                        .param("from", "2026-08-01")
                        .param("to", "2026-08-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("EXPENSE"))
                .andExpect(jsonPath("$.total").value(1000.00))
                .andExpect(jsonPath("$.categories[0].categoryName").value("Moradia"))
                .andExpect(jsonPath("$.categories[0].percentage").value(75.00))
                .andExpect(jsonPath("$.categories[0].transactionCount").value(3));

        verify(reportService).byCategory(from, to, TransactionType.EXPENSE);
    }

    @Test
    void shouldAcceptIncomeType() throws Exception {
        LocalDate from = LocalDate.of(2026, 8, 1);
        LocalDate to = LocalDate.of(2026, 8, 31);
        when(reportService.byCategory(from, to, TransactionType.INCOME))
                .thenReturn(categoryView(from, to, "INCOME"));

        mockMvc.perform(get("/api/v1/reports/by-category")
                        .param("from", "2026-08-01")
                        .param("to", "2026-08-31")
                        .param("type", "income"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("INCOME"));
    }

    @Test
    void shouldRejectInvalidDate() throws Exception {
        mockMvc.perform(get("/api/v1/reports/monthly").param("from", "2026-13-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Argumento inválido"))
                .andExpect(jsonPath("$.details").value("Data inválida em 'from': 2026-13-01"));
    }

    @Test
    void shouldRejectInvalidType() throws Exception {
        mockMvc.perform(get("/api/v1/reports/by-category")
                        .param("from", "2026-08-01")
                        .param("to", "2026-08-31")
                        .param("type", "OTHER"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Argumento inválido"));
    }

    @Test
    void shouldMapServiceValidationErrorToBadRequest() throws Exception {
        when(reportService.monthly(any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new IllegalArgumentException("Data inicial não pode ser posterior à data final"));

        mockMvc.perform(get("/api/v1/reports/monthly")
                        .param("from", "2026-12-31")
                        .param("to", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details")
                        .value("Data inicial não pode ser posterior à data final"));
    }
}
