package com.finance.voice.application.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Relatório por categoria: total do tipo no período e a participação de cada categoria.
 */
public record CategoryReportView(
        LocalDate from,
        LocalDate to,
        String type,
        BigDecimal total,
        List<Category> categories
) {

    public CategoryReportView {
        categories = List.copyOf(categories);
    }

    public record Category(
            String categoryId,
            String categoryName,
            BigDecimal total,
            BigDecimal percentage,
            long transactionCount
    ) {
    }
}
