package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.dashboard.MonthlyEvolutionView;

import java.math.BigDecimal;

public record MonthlyEvolutionResponse(
        String month,
        BigDecimal income,
        BigDecimal expense,
        BigDecimal balance
) {

    public static MonthlyEvolutionResponse from(MonthlyEvolutionView view) {
        return new MonthlyEvolutionResponse(
                view.month(),
                view.income(),
                view.expense(),
                view.balance()
        );
    }
}
