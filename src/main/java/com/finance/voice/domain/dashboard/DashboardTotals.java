package com.finance.voice.domain.dashboard;

import java.math.BigDecimal;

/**
 * Totais de receitas e despesas de um período.
 */
public record DashboardTotals(BigDecimal income, BigDecimal expense) {

    public static DashboardTotals zero() {
        return new DashboardTotals(BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public BigDecimal balance() {
        return income.subtract(expense);
    }
}
