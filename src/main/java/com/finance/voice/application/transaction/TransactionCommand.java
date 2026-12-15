package com.finance.voice.application.transaction;

import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Dados de entrada para criar ou atualizar uma transação.
 *
 * <p>A categoria pode ser informada por {@code categoryId} (preferencial) ou
 * {@code categoryName}. Quando o nome é usado, a categoria é criada se não existir.</p>
 */
public record TransactionCommand(
        TransactionType type,
        BigDecimal amount,
        String description,
        CategoryId categoryId,
        String categoryName,
        LocalDate transactionDate
) {
}
