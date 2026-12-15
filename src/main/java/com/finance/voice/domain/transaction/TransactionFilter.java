package com.finance.voice.domain.transaction;

import com.finance.voice.domain.shared.CategoryId;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Filtro de listagem de transações.
 *
 * <p>Campos nulos significam "sem filtro". A infraestrutura traduz este filtro
 * para SQL; a aplicação nunca monta SQL.</p>
 */
public record TransactionFilter(
        LocalDate from,
        LocalDate to,
        TransactionType type,
        CategoryId categoryId,
        String query
) {

    public TransactionFilter {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("Data inicial não pode ser posterior à data final");
        }
        query = normalizeQuery(query);
    }

    public static TransactionFilter empty() {
        return new TransactionFilter(null, null, null, null, null);
    }

    private static String normalizeQuery(String query) {
        if (query == null) {
            return null;
        }
        String trimmed = query.trim();
        return trimmed.isEmpty() ? null : trimmed.toLowerCase(Locale.ROOT);
    }
}
