package com.finance.voice.application.assistant;

import com.finance.voice.application.transaction.TransactionView;

/**
 * Resultado da confirmação de uma ação pendente.
 */
public record ConfirmedActionView(
        TransactionView executed,
        String message
) {
}
