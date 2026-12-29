package com.finance.voice.application.embedding;

import java.util.List;

/**
 * Porta de busca semântica. A implementação concreta (Ollama) vive na
 * infraestrutura; a aplicação não conhece o provedor de embeddings.
 */
public interface EmbeddingSearchPort {

    List<EmbeddingMatch> search(String query, int topK);

    void evictTransaction(String transactionId);
}
