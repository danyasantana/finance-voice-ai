package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.dashboard.DashboardView;

import java.math.BigDecimal;
import java.util.List;

/**
 * Resumo do dashboard. Valores monetários em BRL.
 */
public record DashboardSummaryResponse(
        String month,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal balance,
        List<CategoryExpenseResponse> expensesByCategory,
        List<MonthlyEvolutionResponse> monthlyEvolution,
        List<TransactionResponse> recentTransactions
) {

    public static DashboardSummaryResponse from(DashboardView view) {
        return new DashboardSummaryResponse(
                view.month(),
                view.totalIncome(),
                view.totalExpense(),
                view.balance(),
                view.expensesByCategory().stream().map(CategoryExpenseResponse::from).toList(),
                view.monthlyEvolution().stream().map(MonthlyEvolutionResponse::from).toList(),
                view.recentTransactions().stream().map(TransactionResponse::from).toList()
        );
    }
}
