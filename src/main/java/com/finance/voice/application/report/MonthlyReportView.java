package com.finance.voice.application.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Relatório mensal: totais do período e a série mês a mês (sem lacunas).
 */
public record MonthlyReportView(
        LocalDate from,
        LocalDate to,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal totalBalance,
        List<Month> months
) {

    public MonthlyReportView {
        months = List.copyOf(months);
    }

    public record Month(
            String month,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal balance
    ) {
    }
}
