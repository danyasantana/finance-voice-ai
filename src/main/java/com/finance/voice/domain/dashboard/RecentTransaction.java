package com.finance.voice.domain.dashboard;

import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.TransactionId;
import com.finance.voice.domain.transaction.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Transação recente já com o nome da categoria resolvido pela projeção SQL.
 */
public record RecentTransaction(
        TransactionId id,
        CategoryId categoryId,
        String categoryName,
        TransactionType type,
        BigDecimal amount,
        String currency,
        String description,
        LocalDate transactionDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
