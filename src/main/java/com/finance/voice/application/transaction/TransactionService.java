package com.finance.voice.application.transaction;

import com.finance.voice.application.category.CategoryService;
import com.finance.voice.application.embedding.EmbeddingSearchPort;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Casos de uso de transações: listagem com filtros, criação, edição e exclusão.
 */
@Service
public class TransactionService {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private static final String UNKNOWN_CATEGORY = "Categoria Desconhecida";

    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;
    private final EmbeddingSearchPort embeddingSearchPort;

    public TransactionService(
            TransactionRepository transactionRepository,
            CategoryService categoryService,
            EmbeddingSearchPort embeddingSearchPort) {
        this.transactionRepository = transactionRepository;
        this.categoryService = categoryService;
        this.embeddingSearchPort = embeddingSearchPort;
    }

    public PageResult<TransactionView> list(TransactionFilter filter, int page, int size) {
        validatePage(page, size);

        PageResult<Transaction> result = transactionRepository.search(filter, page, size);
        Map<CategoryId, String> names = categoryNames();

        List<TransactionView> content = result.content().stream()
                .map(transaction -> TransactionView.from(transaction, names.getOrDefault(transaction.getCategoryId(), UNKNOWN_CATEGORY)))
                .toList();

        return PageResult.of(content, result.page(), result.size(), result.totalElements());
    }

    public List<TransactionView> listAll(TransactionFilter filter) {
        Map<CategoryId, String> names = categoryNames();

        return transactionRepository.searchAll(filter).stream()
                .map(transaction -> TransactionView.from(transaction, names.getOrDefault(transaction.getCategoryId(), UNKNOWN_CATEGORY)))
                .toList();
    }

    public TransactionView get(TransactionId id) {
        Transaction transaction = find(id);
        return TransactionView.from(transaction, categoryName(transaction.getCategoryId()));
    }

    @Transactional
    public TransactionView create(TransactionCommand command) {
        TransactionType type = requireType(command.type());
        BigDecimal amount = requireAmount(command.amount());
        Category category = resolveCategory(command, type);

        Transaction transaction = Transaction.create(
                category.getId(),
                type,
                Money.brl(amount),
                normalizeDescription(command.description()),
                command.transactionDate() != null ? command.transactionDate() : LocalDate.now()
        );

        transactionRepository.insert(transaction);
        evictEmbeddingCacheAfterCommit(transaction.getId().toString());
        return TransactionView.from(transaction, category.getName());
    }

    @Transactional
    public TransactionView update(TransactionId id, TransactionCommand command) {
        Transaction transaction = find(id);
        TransactionType type = requireType(command.type());
        BigDecimal amount = requireAmount(command.amount());
        Category category = resolveCategory(command, type);

        transaction.updateType(type);
        transaction.updateCategoryId(category.getId());
        transaction.updateMoney(Money.brl(amount));
        transaction.updateDescription(normalizeDescription(command.description()));
        if (command.transactionDate() != null) {
            transaction.updateTransactionDate(command.transactionDate());
        }

        transactionRepository.update(transaction);
        evictEmbeddingCacheAfterCommit(id.toString());
        return TransactionView.from(transaction, category.getName());
    }

    @Transactional
    public void delete(TransactionId id) {
        if (!transactionRepository.existsById(id)) {
            throw new NotFoundException("Transação não encontrada: " + id);
        }
        transactionRepository.deleteById(id);
        evictEmbeddingCacheAfterCommit(id.toString());
    }

    private void evictEmbeddingCacheAfterCommit(String transactionId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    embeddingSearchPort.evictTransaction(transactionId);
                }
            });
        } else {
            embeddingSearchPort.evictTransaction(transactionId);
        }
    }

    private Transaction find(TransactionId id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Transação não encontrada: " + id));
    }

    private Category resolveCategory(TransactionCommand command, TransactionType type) {
        Category category;
        if (command.categoryId() != null) {
            category = categoryService.get(command.categoryId());
        } else if (command.categoryName() != null && !command.categoryName().isBlank()) {
            category = categoryService.findOrCreate(command.categoryName(), type);
        } else {
            throw new IllegalArgumentException("Categoria é obrigatória (categoryId ou categoryName)");
        }

        if (category.getType() != type) {
            throw new IllegalArgumentException(
                    "Categoria '" + category.getName() + "' não aceita transações do tipo " + type.getCode());
        }
        return category;
    }

    private Map<CategoryId, String> categoryNames() {
        return categoryService.list(null).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (first, second) -> first));
    }

    private String categoryName(CategoryId categoryId) {
        return categoryService.nameOf(categoryId).orElse(UNKNOWN_CATEGORY);
    }

    private TransactionType requireType(TransactionType type) {
        if (type == null) {
            throw new IllegalArgumentException("Tipo da transação é obrigatório");
        }
        return type;
    }

    private BigDecimal requireAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor da transação deve ser positivo");
        }
        return amount;
    }

    private String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void validatePage(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page deve ser maior ou igual a 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size deve estar entre 1 e " + MAX_PAGE_SIZE);
        }
    }
}
