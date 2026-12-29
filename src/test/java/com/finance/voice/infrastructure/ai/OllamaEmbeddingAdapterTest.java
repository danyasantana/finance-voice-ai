package com.finance.voice.infrastructure.ai;

import com.finance.voice.application.embedding.EmbeddingMatch;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.category.CategoryRepository;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.Money;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionRepository;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.embedding.EmbeddingModel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OllamaEmbeddingAdapterTest {

    @Mock
    private EmbeddingModel embeddingModel;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private OllamaEmbeddingAdapter adapter;

    private Transaction transaction(CategoryId categoryId, String description) {
        return Transaction.create(categoryId, TransactionType.EXPENSE,
                Money.brl(new BigDecimal("80.00")), description, LocalDate.of(2026, 5, 10));
    }

    @Test
    void shouldIncludeCategoryAndDateInEmbeddedText() {
        CategoryId categoryId = CategoryId.generate();
        Transaction transaction = transaction(categoryId, "Compras do mês");
        when(transactionRepository.findAll()).thenReturn(List.of(transaction));
        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(Category.withId(categoryId, "Mercado", TransactionType.EXPENSE)));
        when(embeddingModel.embed(anyString())).thenReturn(new float[]{1f, 0f});

        adapter.search("mercado", 5);

        verify(embeddingModel).embed(org.mockito.ArgumentMatchers.<String>argThat(text ->
                text.contains("Despesa")
                        && text.contains("2026-05-10")
                        && text.contains("na categoria Mercado")
                        && text.contains("Compras do mês")));
    }

    @Test
    void shouldReuseCachedTransactionEmbeddingsAcrossSearches() {
        CategoryId categoryId = CategoryId.generate();
        Transaction first = transaction(categoryId, "Mercado semanal");
        Transaction second = transaction(categoryId, "Farmácia");
        when(transactionRepository.findAll()).thenReturn(List.of(first, second));
        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(Category.withId(categoryId, "Mercado", TransactionType.EXPENSE)));
        when(embeddingModel.embed(anyString())).thenReturn(new float[]{1f, 0f});

        adapter.search("mercado", 5);
        adapter.search("mercado", 5);

        ArgumentCaptor<String> texts = ArgumentCaptor.forClass(String.class);
        verify(embeddingModel, times(4)).embed(texts.capture());
        List<String> embedded = texts.getAllValues();
        assertEquals(2, embedded.stream().filter("mercado"::equals).count());
        assertEquals(1, embedded.stream().filter(t -> t.contains("Mercado semanal")).count());
        assertEquals(1, embedded.stream().filter(t -> t.contains("Farmácia")).count());
    }

    @Test
    void shouldReembedEvictedTransactionAfterEditAndKeepOthersCached() {
        CategoryId categoryId = CategoryId.generate();
        Transaction original = transaction(categoryId, "Mercado semanal");
        Transaction other = transaction(categoryId, "Farmácia");
        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(Category.withId(categoryId, "Mercado", TransactionType.EXPENSE)));
        when(embeddingModel.embed(anyString())).thenAnswer(invocation -> {
            String text = invocation.getArgument(0);
            return text != null && text.contains("Farmácia")
                    ? new float[]{0f, 1f}
                    : new float[]{1f, 0f};
        });

        when(transactionRepository.findAll()).thenReturn(List.of(original, other));
        adapter.search("mercado", 5);

        Transaction edited = Transaction.withId(
                original.getId(), categoryId, TransactionType.EXPENSE,
                Money.brl(new BigDecimal("150.00")), "Mercado semanal atualizado",
                original.getTransactionDate(), original.getCreatedAt(), original.getUpdatedAt());
        when(transactionRepository.findAll()).thenReturn(List.of(edited, other));

        adapter.evictTransaction(original.getId().toString());
        List<EmbeddingMatch> results = adapter.search("mercado", 5);

        assertEquals(2, results.size());
        assertEquals("Mercado semanal atualizado", results.getFirst().transaction().getDescription());
        verify(embeddingModel, times(2)).embed(org.mockito.ArgumentMatchers.<String>argThat(text -> text.contains("Mercado semanal")));
        verify(embeddingModel, times(1)).embed(org.mockito.ArgumentMatchers.<String>argThat(text -> text.contains("Farmácia")));
    }
}
