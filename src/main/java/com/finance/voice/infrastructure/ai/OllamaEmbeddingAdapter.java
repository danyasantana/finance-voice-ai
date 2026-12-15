package com.finance.voice.infrastructure.ai;

import com.finance.voice.application.embedding.EmbeddingMatch;
import com.finance.voice.application.embedding.EmbeddingSearchPort;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Adaptador de busca semântica com embeddings locais do Ollama.
 *
 * <p>Mantém a paridade atual: cada transação é vetorizada a cada consulta e a
 * similaridade é calculada em memória. pgvector fica como evolução futura.</p>
 */
@Service
public class OllamaEmbeddingAdapter implements EmbeddingSearchPort {

    private static final Logger log = LoggerFactory.getLogger(OllamaEmbeddingAdapter.class);

    private final EmbeddingModel embeddingModel;
    private final TransactionRepository transactionRepository;

    public OllamaEmbeddingAdapter(EmbeddingModel embeddingModel, TransactionRepository transactionRepository) {
        this.embeddingModel = embeddingModel;
        this.transactionRepository = transactionRepository;
    }

    @Override
    public List<EmbeddingMatch> search(String query, int topK) {
        log.info("Performing semantic search for: {}", query);

        List<Transaction> allTransactions = transactionRepository.findAll();
        if (allTransactions.isEmpty()) {
            return List.of();
        }

        float[] queryEmbedding = embeddingModel.embed(query);

        List<EmbeddingMatch> scoredTransactions = new ArrayList<>();
        for (Transaction transaction : allTransactions) {
            float[] transactionEmbedding = embeddingModel.embed(buildTransactionText(transaction));
            scoredTransactions.add(new EmbeddingMatch(
                    transaction, cosineSimilarity(queryEmbedding, transactionEmbedding)));
        }

        return scoredTransactions.stream()
                .sorted(Comparator.comparingDouble(EmbeddingMatch::score).reversed())
                .limit(topK)
                .toList();
    }

    private String buildTransactionText(Transaction transaction) {
        StringBuilder sb = new StringBuilder();
        sb.append(transaction.getType().getDescription());
        sb.append(" de R$ ").append(transaction.getMoney().amount().toPlainString());
        if (transaction.getDescription() != null) {
            sb.append(" - ").append(transaction.getDescription());
        }
        return sb.toString();
    }

    private double cosineSimilarity(float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("Vectors must have the same length");
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        double denominator = Math.sqrt(normA) * Math.sqrt(normB);
        return denominator == 0.0 ? 0.0 : dotProduct / denominator;
    }
}
