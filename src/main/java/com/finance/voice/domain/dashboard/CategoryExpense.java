package com.finance.voice.domain.dashboard;

import com.finance.voice.domain.shared.CategoryId;

import java.math.BigDecimal;

/**
 * Despesas agrupadas por categoria em um período.
 */
public record CategoryExpense(CategoryId categoryId, String categoryName, BigDecimal total) {
}
