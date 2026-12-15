package com.finance.voice.interfaces.rest.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Prévia da operação proposta pela IA, exibida antes da confirmação.
 */
public record TransactionPreviewResponse(
        String type,
        BigDecimal amount,
        String currency,
        String description,
        String categoryName,
        LocalDate transactionDate
) {
}
