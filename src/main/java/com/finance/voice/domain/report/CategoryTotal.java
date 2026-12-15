package com.finance.voice.domain.report;

import com.finance.voice.domain.shared.CategoryId;

import java.math.BigDecimal;

/**
 * Total movimentado por uma categoria em um período.
 */
public record CategoryTotal(
        CategoryId categoryId,
        String categoryName,
        BigDecimal total,
        long transactionCount
) {
}
