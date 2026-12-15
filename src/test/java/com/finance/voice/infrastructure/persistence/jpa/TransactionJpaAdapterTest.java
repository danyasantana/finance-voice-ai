package com.finance.voice.infrastructure.persistence.jpa;

import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.Money;
import com.finance.voice.domain.shared.PageResult;
import com.finance.voice.domain.shared.TransactionId;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionFilter;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionJpaAdapterTest {

    @Mock
    private TransactionJpaRepository repository;

    @InjectMocks
    private TransactionJpaAdapter adapter;

    private final CategoryId categoryId = CategoryId.generate();
    private final LocalDate date = LocalDate.of(2024, 1, 10);
    private final LocalDateTime createdAt = LocalDateTime.of(2024, 1, 10, 12, 0);

    private Transaction transaction() {
        return Transaction.withId(
                TransactionId.generate(),
                categoryId,
                TransactionType.EXPENSE,
                Money.brl(new BigDecimal("50.00")),
                "Almoço",
                date,
                createdAt,
                createdAt
        );
    }

    private TransactionJpaEntity entity(Transaction transaction) {
        return new TransactionJpaEntity(
                transaction.getId().value(),
                transaction.getCategoryId().value(),
                transaction.getType(),
                transaction.getMoney().amount(),
                transaction.getMoney().currency().getCode(),
                transaction.getDescription(),
                transaction.getTransactionDate(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt()
        );
    }

    @Test
    void shouldInsertTransaction() {
        Transaction transaction = transaction();
        when(repository.saveAndFlush(any(TransactionJpaEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Transaction result = adapter.insert(transaction);

        assertSame(transaction, result);
    }

    @Test
    void shouldMapEntityToDomain() {
        Transaction transaction = transaction();
        when(repository.findById(transaction.getId().value()))
                .thenReturn(Optional.of(entity(transaction)));

        Transaction result = adapter.findById(transaction.getId()).orElseThrow();

        assertEquals(transaction.getId(), result.getId());
        assertEquals(categoryId, result.getCategoryId());
        assertEquals(0, new BigDecimal("50.00").compareTo(result.getMoney().amount()));
        assertEquals("BRL", result.getMoney().currency().getCode());
        assertEquals("Almoço", result.getDescription());
        assertEquals(date, result.getTransactionDate());
        assertEquals(createdAt, result.getCreatedAt());
    }

    @Test
    void shouldReturnPagedResult() {
        Transaction transaction = transaction();
        PageRequest request = PageRequest.of(1, 2);
        when(repository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(entity(transaction)), request, 5));

        PageResult<Transaction> result = adapter.search(TransactionFilter.empty(), 1, 2);

        assertEquals(1, result.content().size());
        assertEquals(1, result.page());
        assertEquals(2, result.size());
        assertEquals(5, result.totalElements());
        assertEquals(3, result.totalPages());
    }

    @Test
    void shouldSearchAllWithDefaultOrder() {
        Transaction transaction = transaction();
        when(repository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(entity(transaction)));

        List<Transaction> result = adapter.searchAll(TransactionFilter.empty());

        assertEquals(1, result.size());
        assertEquals("Almoço", result.getFirst().getDescription());
    }

    @Test
    void shouldFindAllInDefaultOrder() {
        Transaction transaction = transaction();
        when(repository.findAll(any(Sort.class))).thenReturn(List.of(entity(transaction)));

        List<Transaction> result = adapter.findAll();

        assertEquals(1, result.size());
        assertTrue(result.getFirst().isExpense());
    }

    @Test
    void shouldFindByDateRange() {
        Transaction transaction = transaction();
        when(repository.findByTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(date, date))
                .thenReturn(List.of(entity(transaction)));

        List<Transaction> result = adapter.findByTransactionDateBetween(date, date);

        assertEquals(1, result.size());
    }

    @Test
    void shouldCountByCategory() {
        when(repository.countByCategoryId(categoryId.value())).thenReturn(3L);

        assertEquals(3L, adapter.countByCategoryId(categoryId));
    }

    @Test
    void shouldCheckExistence() {
        TransactionId id = TransactionId.generate();
        when(repository.existsById(id.value())).thenReturn(true);

        assertTrue(adapter.existsById(id));
    }

    @Test
    void shouldTranslateDeleteViolationToConflict() {
        TransactionId id = TransactionId.generate();
        doThrow(new DataIntegrityViolationException("fk")).when(repository).flush();

        assertThrows(ConflictException.class, () -> adapter.deleteById(id));
    }
}
