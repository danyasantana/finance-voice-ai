package com.finance.voice.application.transaction;

import com.finance.voice.domain.transaction.Transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Modelo de saída de uma transação para a camada de aplicação.
 * Tipos do domínio são convertidos para tipos simples.
 */
public record TransactionView(
        String id,
        String categoryId,
        String categoryName,
        String type,
        BigDecimal amount,
        String currency,
        String description,
        LocalDate transactionDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static TransactionView from(Transaction transaction, String categoryName) {
        return new TransactionView(
                transaction.getId().toString(),
                transaction.getCategoryId().toString(),
                categoryName,
                transaction.getType().getCode(),
                transaction.getMoney().amount(),
                transaction.getMoney().currency().getCode(),
                transaction.getDescription(),
                transaction.getTransactionDate(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt()
        );
    }
}
