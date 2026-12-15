package com.finance.voice.application.embedding;

import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.category.CategoryRepository;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.Money;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SemanticSearchServiceTest {

    @Mock
    private EmbeddingSearchPort embeddingSearchPort;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private SemanticSearchService semanticSearchService;

    private Transaction transaction(CategoryId categoryId) {
        return Transaction.create(categoryId, TransactionType.EXPENSE,
                Money.brl(new BigDecimal("50.00")), "Almoço", LocalDate.of(2026, 8, 18));
    }

    @Test
    void shouldMapMatchesResolvingCategoryNames() {
        CategoryId categoryId = CategoryId.generate();
        Transaction transaction = transaction(categoryId);
        when(embeddingSearchPort.search("almoço", 5))
                .thenReturn(List.of(new EmbeddingMatch(transaction, 0.91)));
        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(Category.withId(categoryId, "Alimentação", TransactionType.EXPENSE)));

        List<SemanticSearchView> results = semanticSearchService.search("  almoço  ", 5);

        assertEquals(1, results.size());
        assertEquals(0.91, results.getFirst().score());
        assertEquals("Alimentação", results.getFirst().transaction().categoryName());
        assertEquals(new BigDecimal("50.00"), results.getFirst().transaction().amount());
        verify(embeddingSearchPort).search("almoço", 5);
    }

    @Test
    void shouldTolerateMissingCategory() {
        CategoryId categoryId = CategoryId.generate();
        when(embeddingSearchPort.search("almoço", 5))
                .thenReturn(List.of(new EmbeddingMatch(transaction(categoryId), 0.5)));
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.empty());

        SemanticSearchView view = semanticSearchService.search("almoço", 5).getFirst();

        assertNull(view.transaction().categoryName());
    }

    @Test
    void shouldReturnEmptyWhenThereAreNoMatches() {
        when(embeddingSearchPort.search("nada", 5)).thenReturn(List.of());

        assertEquals(List.of(), semanticSearchService.search("nada", 5));
    }

    @Test
    void shouldRejectBlankQuery() {
        assertThrows(IllegalArgumentException.class, () -> semanticSearchService.search("   ", 5));
    }
}
