package com.finance.voice.application.embedding;

import com.finance.voice.domain.transaction.Transaction;

/**
 * Correspondência entre uma transação e a similaridade semântica da consulta.
 */
public record EmbeddingMatch(Transaction transaction, double score) {
}
