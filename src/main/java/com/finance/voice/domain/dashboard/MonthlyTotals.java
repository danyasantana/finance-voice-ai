package com.finance.voice.domain.dashboard;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Receitas e despesas de um mês fechado.
 */
public record MonthlyTotals(YearMonth month, BigDecimal income, BigDecimal expense) {

    public BigDecimal balance() {
        return income.subtract(expense);
    }
}
