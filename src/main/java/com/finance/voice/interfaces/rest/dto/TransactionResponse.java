package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.transaction.TransactionView;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TransactionResponse(
        String id,
        String categoryId,
        String categoryName,
        String type,
        MoneyResponse money,
        String description,
        LocalDate transactionDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static TransactionResponse from(TransactionView view) {
        return new TransactionResponse(
                view.id(),
                view.categoryId(),
                view.categoryName(),
                view.type(),
                new MoneyResponse(view.amount(), view.currency()),
                view.description(),
                view.transactionDate(),
                view.createdAt(),
                view.updatedAt()
        );
    }
}
