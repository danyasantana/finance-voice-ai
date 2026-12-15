package com.finance.voice.application.embedding;

import com.finance.voice.application.transaction.TransactionView;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.category.CategoryRepository;
import com.finance.voice.domain.shared.CategoryId;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Caso de uso da busca semântica: consulta a porta de embeddings e traduz o
 * resultado para DTOs de aplicação, resolvendo o nome da categoria.
 */
@Service
public class SemanticSearchService {

    private final EmbeddingSearchPort embeddingSearchPort;
    private final CategoryRepository categoryRepository;

    public SemanticSearchService(
            EmbeddingSearchPort embeddingSearchPort,
            CategoryRepository categoryRepository) {
        this.embeddingSearchPort = embeddingSearchPort;
        this.categoryRepository = categoryRepository;
    }

    public List<SemanticSearchView> search(String query, int topK) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Consulta é obrigatória");
        }

        List<EmbeddingMatch> matches = embeddingSearchPort.search(query.trim(), topK);
        Map<CategoryId, String> categoryNames = new HashMap<>();

        return matches.stream()
                .map(match -> new SemanticSearchView(
                        TransactionView.from(match.transaction(),
                                categoryName(match.transaction().getCategoryId(), categoryNames)),
                        match.score()))
                .toList();
    }

    private String categoryName(CategoryId categoryId, Map<CategoryId, String> cache) {
        return cache.computeIfAbsent(categoryId, id -> categoryRepository.findById(id)
                .map(Category::getName)
                .orElse(null));
    }
}
