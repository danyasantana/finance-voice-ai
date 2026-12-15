package com.finance.voice.application.embedding;

import com.finance.voice.application.transaction.TransactionView;

/**
 * Resultado de busca semântica já traduzido para a camada de aplicação.
 */
public record SemanticSearchView(TransactionView transaction, double score) {
}
