package com.finance.voice.infrastructure.persistence.jpa;

import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.Currency;
import com.finance.voice.domain.shared.Money;
import com.finance.voice.domain.shared.PageResult;
import com.finance.voice.domain.shared.TransactionId;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionFilter;
import com.finance.voice.domain.transaction.TransactionRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
@ConditionalOnProperty(name = "app.persistence", havingValue = "jpa", matchIfMissing = true)
public class TransactionJpaAdapter implements TransactionRepository {

    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.desc("transactionDate"),
            Sort.Order.desc("createdAt")
    );

    private final TransactionJpaRepository repository;

    public TransactionJpaAdapter(TransactionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public Transaction insert(Transaction transaction) {
        repository.saveAndFlush(toEntity(transaction));
        return transaction;
    }

    @Override
    @Transactional
    public Transaction update(Transaction transaction) {
        repository.saveAndFlush(toEntity(transaction));
        return transaction;
    }

    @Override
    public Optional<Transaction> findById(TransactionId id) {
        return repository.findById(id.value()).map(this::toDomain);
    }

    @Override
    public List<Transaction> findAll() {
        return repository.findAll(DEFAULT_SORT).stream().map(this::toDomain).toList();
    }

    @Override
    public List<Transaction> findByTransactionDateBetween(LocalDate start, LocalDate end) {
        return repository.findByTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(start, end)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public PageResult<Transaction> search(TransactionFilter filter, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, DEFAULT_SORT);
        Page<TransactionJpaEntity> result = repository.findAll(TransactionSpecifications.from(filter), pageRequest);

        List<Transaction> content = result.getContent().stream().map(this::toDomain).toList();
        return PageResult.of(content, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Override
    public List<Transaction> searchAll(TransactionFilter filter) {
        return repository.findAll(TransactionSpecifications.from(filter), DEFAULT_SORT)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public long countByCategoryId(CategoryId categoryId) {
        return repository.countByCategoryId(categoryId.value());
    }

    @Override
    @Transactional
    public void deleteById(TransactionId id) {
        try {
            repository.deleteById(id.value());
            repository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Transação em uso e não pode ser excluída");
        }
    }

    @Override
    public boolean existsById(TransactionId id) {
        return repository.existsById(id.value());
    }

    private Transaction toDomain(TransactionJpaEntity entity) {
        return Transaction.withId(
                TransactionId.of(entity.getId()),
                CategoryId.of(entity.getCategoryId()),
                entity.getType(),
                new Money(entity.getAmount(), Currency.fromCode(entity.getCurrency())),
                entity.getDescription(),
                entity.getTransactionDate(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private TransactionJpaEntity toEntity(Transaction transaction) {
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
}
