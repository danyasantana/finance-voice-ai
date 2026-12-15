package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.report.MonthlyReportView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record MonthlyReportResponse(
        LocalDate from,
        LocalDate to,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal totalBalance,
        List<MonthResponse> months
) {

    public record MonthResponse(
            String month,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal balance
    ) {
    }

    public static MonthlyReportResponse from(MonthlyReportView view) {
        return new MonthlyReportResponse(
                view.from(),
                view.to(),
                view.totalIncome(),
                view.totalExpense(),
                view.totalBalance(),
                view.months().stream()
                        .map(month -> new MonthResponse(
                                month.month(), month.income(), month.expense(), month.balance()))
                        .toList()
        );
    }
}
