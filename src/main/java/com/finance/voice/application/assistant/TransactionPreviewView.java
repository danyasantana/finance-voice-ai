package com.finance.voice.application.assistant;

import com.finance.voice.domain.assistant.TransactionProposal;
import com.finance.voice.domain.shared.Currency;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Prévia da operação que aguarda confirmação.
 */
public record TransactionPreviewView(
        String type,
        BigDecimal amount,
        String currency,
        String description,
        String categoryName,
        LocalDate transactionDate
) {

    public static TransactionPreviewView from(TransactionProposal proposal) {
        return new TransactionPreviewView(
                proposal.type().getCode(),
                proposal.amount(),
                Currency.BRL.getCode(),
                proposal.description(),
                proposal.categoryName(),
                proposal.transactionDate()
        );
    }
}
