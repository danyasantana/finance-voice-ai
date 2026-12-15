package com.finance.voice.application.dashboard;

import java.math.BigDecimal;

/**
 * Ponto da evolução mensal (últimos meses até o mês consultado).
 */
public record MonthlyEvolutionView(
        String month,
        BigDecimal income,
        BigDecimal expense,
        BigDecimal balance
) {
}
