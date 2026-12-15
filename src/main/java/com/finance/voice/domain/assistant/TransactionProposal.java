package com.finance.voice.domain.assistant;

import com.finance.voice.domain.transaction.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Proposta de transação interpretada pela IA. Não é uma transação persistida:
 * só vira transação depois da confirmação explícita do usuário.
 */
public record TransactionProposal(
        TransactionType type,
        BigDecimal amount,
        String description,
        String categoryName,
        LocalDate transactionDate
) {

    public TransactionProposal {
        if (type == null) {
            throw new IllegalArgumentException("Tipo da proposta é obrigatório");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Valor da proposta deve ser positivo");
        }
        if (categoryName == null || categoryName.isBlank()) {
            throw new IllegalArgumentException("Categoria da proposta é obrigatória");
        }
        categoryName = categoryName.trim();
    }
}
