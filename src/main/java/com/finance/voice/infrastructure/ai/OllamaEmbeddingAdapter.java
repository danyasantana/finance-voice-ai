package com.finance.voice.infrastructure.ai;

import com.finance.voice.application.embedding.EmbeddingMatch;
import com.finance.voice.application.embedding.EmbeddingSearchPort;
import com.finance.voice.domain.category.CategoryRepository;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador de busca semântica com embeddings locais do Ollama.
 *
 * <p>Calcula similaridade em memória (sem pgvector) e mantém cache por transação
 * para evitar re-embed de tudo a cada consulta. O cache é invalidado em
 * criação/edição/exclusão de transação.</p>
 */
@Service
public class OllamaEmbeddingAdapter implements EmbeddingSearchPort {

    private static final Logger log = LoggerFactory.getLogger(OllamaEmbeddingAdapter.class);

    private final EmbeddingModel embeddingModel;
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final Map<String, float[]> cache = new ConcurrentHashMap<>();

    public OllamaEmbeddingAdapter(
            EmbeddingModel embeddingModel,
            TransactionRepository transactionRepository,
            CategoryRepository categoryRepository) {
        this.embeddingModel = embeddingModel;
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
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
            float[] transactionEmbedding = embeddingFor(transaction);
            scoredTransactions.add(new EmbeddingMatch(
                    transaction, cosineSimilarity(queryEmbedding, transactionEmbedding)));
        }

        return scoredTransactions.stream()
                .sorted(Comparator.comparingDouble(EmbeddingMatch::score).reversed())
                .limit(topK)
                .toList();
    }

    @Override
    public void evictTransaction(String transactionId) {
        if (transactionId != null) {
            cache.remove(transactionId);
        }
    }

    private float[] embeddingFor(Transaction transaction) {
        String key = transaction.getId().toString();
        return cache.computeIfAbsent(key, ignored -> embeddingModel.embed(buildTransactionText(transaction)));
    }

    private String buildTransactionText(Transaction transaction) {
        StringBuilder sb = new StringBuilder();
        sb.append(transaction.getType().getDescription());
        sb.append(" de R$ ").append(transaction.getMoney().amount().toPlainString());
        sb.append(" em ").append(transaction.getTransactionDate());
        String categoryName = resolveCategoryName(transaction.getCategoryId());
        if (categoryName != null && !categoryName.isBlank()) {
            sb.append(" na categoria ").append(categoryName);
        }
        if (transaction.getDescription() != null && !transaction.getDescription().isBlank()) {
            sb.append(" - ").append(transaction.getDescription());
        }
        return sb.toString();
    }

    private String resolveCategoryName(CategoryId categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findById(categoryId)
                .map(category -> category.getName())
                .orElse(null);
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
