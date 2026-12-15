package com.finance.voice.domain.transaction;

import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.PageResult;
import com.finance.voice.domain.shared.TransactionId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository {

    Transaction insert(Transaction transaction);

    Transaction update(Transaction transaction);

    Optional<Transaction> findById(TransactionId id);

    List<Transaction> findAll();

    List<Transaction> findByTransactionDateBetween(LocalDate start, LocalDate end);

    PageResult<Transaction> search(TransactionFilter filter, int page, int size);

    List<Transaction> searchAll(TransactionFilter filter);

    long countByCategoryId(CategoryId categoryId);

    void deleteById(TransactionId id);

    boolean existsById(TransactionId id);
}
