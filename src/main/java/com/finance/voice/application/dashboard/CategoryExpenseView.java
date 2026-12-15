package com.finance.voice.application.dashboard;

import java.math.BigDecimal;

/**
 * Despesa de uma categoria dentro do mês, com participação percentual.
 */
public record CategoryExpenseView(
        String categoryId,
        String categoryName,
        BigDecimal total,
        BigDecimal percentage
) {
}
