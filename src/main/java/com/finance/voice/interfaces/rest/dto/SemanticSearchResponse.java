package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.embedding.SemanticSearchView;

/**
 * Resultado de busca semântica exposto pela API.
 */
public record SemanticSearchResponse(TransactionResponse transaction, double score) {

    public static SemanticSearchResponse from(SemanticSearchView view) {
        return new SemanticSearchResponse(
                TransactionResponse.from(view.transaction()),
                view.score()
        );
    }
}
