package com.finance.voice.application.transaction;

import com.finance.voice.application.category.CategoryService;
import com.finance.voice.application.exception.NotFoundException;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.Money;
import com.finance.voice.domain.shared.PageResult;
import com.finance.voice.domain.shared.TransactionId;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionFilter;
import com.finance.voice.domain.transaction.TransactionRepository;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CategoryService categoryService;

    @Mock
    private com.finance.voice.application.embedding.EmbeddingSearchPort embeddingSearchPort;

    @InjectMocks
    private TransactionService transactionService;

    private Category category(String name, TransactionType type) {
        return Category.withId(CategoryId.generate(), name, type);
    }

    private Transaction transaction(Category category, TransactionType type, String amount, String description) {
        Transaction transaction = Transaction.create(
                category.getId(),
                type,
                Money.brl(new BigDecimal(amount)),
                description,
                LocalDate.of(2024, 1, 10)
        );
        return transaction;
    }

    @Test
    void shouldListPagedTransactionsWithCategoryNames() {
        Category category = category("Alimentação", TransactionType.EXPENSE);
        Transaction transaction = transaction(category, TransactionType.EXPENSE, "50.00", "Almoço");

        when(categoryService.list(null)).thenReturn(List.of(category));
        when(transactionRepository.search(any(TransactionFilter.class), eq(1), eq(10)))
                .thenReturn(PageResult.of(List.of(transaction), 1, 10, 11));

        PageResult<TransactionView> result = transactionService.list(TransactionFilter.empty(), 1, 10);

        assertEquals(1, result.content().size());
        assertEquals("Alimentação", result.content().getFirst().categoryName());
        assertEquals(new BigDecimal("50.00"), result.content().getFirst().amount());
        assertEquals(LocalDate.of(2024, 1, 10), result.content().getFirst().transactionDate());
        assertEquals(1, result.page());
        assertEquals(2, result.totalPages());
        assertEquals(11, result.totalElements());
    }

    @Test
    void shouldFallBackToUnknownCategoryWhenCategoryIsGone() {
        CategoryId missing = CategoryId.generate();
        Transaction transaction = Transaction.create(
                missing, TransactionType.EXPENSE, Money.brl(new BigDecimal("10.00")), "Café");

        when(categoryService.list(null)).thenReturn(List.of());
        when(transactionRepository.searchAll(any(TransactionFilter.class))).thenReturn(List.of(transaction));

        List<TransactionView> result = transactionService.listAll(TransactionFilter.empty());

        assertEquals("Categoria Desconhecida", result.getFirst().categoryName());
    }

    @Test
    void shouldListAllWithFilter() {
        TransactionFilter filter = new TransactionFilter(
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31),
                TransactionType.EXPENSE, null, "almoço");

        when(categoryService.list(null)).thenReturn(List.of());
        when(transactionRepository.searchAll(filter)).thenReturn(List.of());

        assertTrue(transactionService.listAll(filter).isEmpty());
        verify(transactionRepository).searchAll(filter);
    }

    @Test
    void shouldCreateTransactionUsingCategoryId() {
        Category category = category("Salário", TransactionType.INCOME);
        when(categoryService.get(category.getId())).thenReturn(category);
        when(transactionRepository.insert(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionView view = transactionService.create(new TransactionCommand(
                TransactionType.INCOME,
                new BigDecimal("5000.00"),
                "  Pagamento  ",
                category.getId(),
                null,
                LocalDate.of(2024, 2, 1)
        ));

        assertEquals(category.getId().toString(), view.categoryId());
        assertEquals("Salário", view.categoryName());
        assertEquals("Pagamento", view.description());
        assertEquals("INCOME", view.type());
        assertEquals(LocalDate.of(2024, 2, 1), view.transactionDate());
        assertNotNull(view.id());

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).insert(captor.capture());
        assertEquals(0, new BigDecimal("5000.00").compareTo(captor.getValue().getMoney().amount()));
        verify(embeddingSearchPort).evictTransaction(captor.getValue().getId().toString());
    }

    @Test
    void shouldCreateTransactionUsingCategoryNameAndDefaultDate() {
        Category category = category("Transporte", TransactionType.EXPENSE);
        when(categoryService.findOrCreate("Transporte", TransactionType.EXPENSE)).thenReturn(category);
        when(transactionRepository.insert(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionView view = transactionService.create(new TransactionCommand(
                TransactionType.EXPENSE,
                new BigDecimal("12.50"),
                "Ônibus",
                null,
                "Transporte",
                null
        ));

        assertEquals(LocalDate.now(), view.transactionDate());
        verify(categoryService).findOrCreate("Transporte", TransactionType.EXPENSE);
    }

    @Test
    void shouldRejectCategoryTypeMismatch() {
        Category category = category("Alimentação", TransactionType.EXPENSE);
        when(categoryService.get(category.getId())).thenReturn(category);

        assertThrows(IllegalArgumentException.class, () -> transactionService.create(new TransactionCommand(
                TransactionType.INCOME,
                new BigDecimal("10.00"),
                "Erro",
                category.getId(),
                null,
                null
        )));

        verify(transactionRepository, never()).insert(any(Transaction.class));
    }

    @Test
    void shouldRejectMissingCategory() {
        assertThrows(IllegalArgumentException.class, () -> transactionService.create(new TransactionCommand(
                TransactionType.INCOME,
                new BigDecimal("10.00"),
                "Sem categoria",
                null,
                "  ",
                null
        )));

        verifyNoInteractions(transactionRepository);
    }

    @Test
    void shouldRejectNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> transactionService.create(new TransactionCommand(
                TransactionType.INCOME,
                BigDecimal.ZERO,
                "Zero",
                null,
                "Salário",
                null
        )));

        verifyNoInteractions(transactionRepository);
    }

    @Test
    void shouldRejectMissingType() {
        assertThrows(IllegalArgumentException.class, () -> transactionService.create(new TransactionCommand(
                null,
                new BigDecimal("10.00"),
                "Sem tipo",
                null,
                "Salário",
                null
        )));

        verifyNoInteractions(transactionRepository);
    }

    @Test
    void shouldUpdateTransaction() {
        Category expense = category("Alimentação", TransactionType.EXPENSE);
        Transaction existing = Transaction.withId(
                TransactionId.generate(),
                expense.getId(),
                TransactionType.EXPENSE,
                Money.brl(new BigDecimal("10.00")),
                "Antigo",
                LocalDate.of(2024, 1, 1),
                java.time.LocalDateTime.now(),
                java.time.LocalDateTime.now()
        );

        when(transactionRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(categoryService.get(expense.getId())).thenReturn(expense);
        when(transactionRepository.update(existing)).thenReturn(existing);

        TransactionView view = transactionService.update(existing.getId(), new TransactionCommand(
                TransactionType.EXPENSE,
                new BigDecimal("99.90"),
                "Novo",
                expense.getId(),
                null,
                LocalDate.of(2024, 3, 5)
        ));

        assertEquals("Novo", view.description());
        assertEquals(0, new BigDecimal("99.90").compareTo(view.amount()));
        assertEquals(LocalDate.of(2024, 3, 5), view.transactionDate());
        verify(transactionRepository).update(existing);
        verify(embeddingSearchPort).evictTransaction(existing.getId().toString());
    }

    @Test
    void shouldFailUpdateWhenTransactionDoesNotExist() {
        TransactionId id = TransactionId.generate();
        when(transactionRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> transactionService.update(id, new TransactionCommand(
                TransactionType.EXPENSE,
                new BigDecimal("10.00"),
                "Nada",
                CategoryId.generate(),
                null,
                null
        )));

        verify(transactionRepository, never()).update(any(Transaction.class));
    }

    @Test
    void shouldFailGetWhenTransactionDoesNotExist() {
        TransactionId id = TransactionId.generate();
        when(transactionRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> transactionService.get(id));
    }

    @Test
    void shouldDeleteTransaction() {
        TransactionId id = TransactionId.generate();
        when(transactionRepository.existsById(id)).thenReturn(true);

        transactionService.delete(id);

        verify(transactionRepository).deleteById(id);
        verify(embeddingSearchPort).evictTransaction(id.toString());
    }

    @Test
    void shouldFailDeleteWhenTransactionDoesNotExist() {
        TransactionId id = TransactionId.generate();
        when(transactionRepository.existsById(id)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> transactionService.delete(id));

        verify(transactionRepository, never()).deleteById(any(TransactionId.class));
    }

    @Test
    void shouldValidatePageParameters() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.list(TransactionFilter.empty(), -1, 10));
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.list(TransactionFilter.empty(), 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.list(TransactionFilter.empty(), 0, TransactionService.MAX_PAGE_SIZE + 1));

        verifyNoInteractions(transactionRepository);
    }
}
