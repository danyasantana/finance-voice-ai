package com.finance.voice.application.dashboard;

import com.finance.voice.application.transaction.TransactionView;

import java.math.BigDecimal;
import java.util.List;

/**
 * Resumo do dashboard para um mês.
 *
 * <p>{@code totalIncome}, {@code totalExpense} e {@code balance} referem-se ao mês
 * consultado (saldo do mês, não acumulado).</p>
 */
public record DashboardView(
        String month,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal balance,
        List<CategoryExpenseView> expensesByCategory,
        List<MonthlyEvolutionView> monthlyEvolution,
        List<TransactionView> recentTransactions
) {

    public DashboardView {
        expensesByCategory = List.copyOf(expensesByCategory);
        monthlyEvolution = List.copyOf(monthlyEvolution);
        recentTransactions = List.copyOf(recentTransactions);
    }
}
