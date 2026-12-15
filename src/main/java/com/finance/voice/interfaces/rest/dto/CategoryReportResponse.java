package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.report.CategoryReportView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CategoryReportResponse(
        LocalDate from,
        LocalDate to,
        String type,
        BigDecimal total,
        List<CategoryResponse> categories
) {

    public record CategoryResponse(
            String categoryId,
            String categoryName,
            BigDecimal total,
            BigDecimal percentage,
            long transactionCount
    ) {
    }

    public static CategoryReportResponse from(CategoryReportView view) {
        return new CategoryReportResponse(
                view.from(),
                view.to(),
                view.type(),
                view.total(),
                view.categories().stream()
                        .map(category -> new CategoryResponse(
                                category.categoryId(), category.categoryName(), category.total(),
                                category.percentage(), category.transactionCount()))
                        .toList()
        );
    }
}
