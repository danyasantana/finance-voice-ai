package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.dashboard.CategoryExpenseView;

import java.math.BigDecimal;

public record CategoryExpenseResponse(
        String categoryId,
        String categoryName,
        BigDecimal total,
        BigDecimal percentage
) {

    public static CategoryExpenseResponse from(CategoryExpenseView view) {
        return new CategoryExpenseResponse(
                view.categoryId(),
                view.categoryName(),
                view.total(),
                view.percentage()
        );
    }
}
