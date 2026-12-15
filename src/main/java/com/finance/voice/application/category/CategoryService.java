package com.finance.voice.application.category;

import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.application.exception.DuplicateCategoryNameException;
import com.finance.voice.application.exception.NotFoundException;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.category.CategoryRepository;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionRepository;
import com.finance.voice.domain.transaction.TransactionType;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de categorias.
 *
 * <p>Concentra as regras que antes viviam nos controllers: normalização do nome,
 * unicidade por (nome sem diferenciar maiúsculas + tipo) e bloqueio de exclusão
 * quando a categoria está em uso.</p>
 */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;

    public CategoryService(CategoryRepository categoryRepository, TransactionRepository transactionRepository) {
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
    }

    public List<Category> list(TransactionType type) {
        return type == null ? categoryRepository.findAll() : categoryRepository.findByType(type);
    }

    public Category get(CategoryId id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Categoria não encontrada: " + id));
    }

    public Optional<String> nameOf(CategoryId id) {
        return categoryRepository.findById(id).map(Category::getName);
    }

    public Category create(String name, TransactionType type) {
        requireType(type);
        String normalized = normalizeName(name);

        if (categoryRepository.findByNameIgnoreCaseAndType(normalized, type).isPresent()) {
            throw new DuplicateCategoryNameException(normalized, type);
        }

        return categoryRepository.save(Category.create(normalized, type));
    }

    /**
     * Resolve uma categoria por nome e tipo, criando-a se necessário.
     *
     * <p>Usado pelo cadastro de transações e pelas ferramentas da IA. Tolera corrida
     * entre duas requisições: se o insert falhar por duplicidade, relê o registro.</p>
     */
    public Category findOrCreate(String name, TransactionType type) {
        requireType(type);
        String normalized = normalizeName(name);

        Optional<Category> existing = categoryRepository.findByNameIgnoreCaseAndType(normalized, type);
        if (existing.isPresent()) {
            return existing.get();
        }

        try {
            return categoryRepository.save(Category.create(normalized, type));
        } catch (DuplicateCategoryNameException e) {
            return categoryRepository.findByNameIgnoreCaseAndType(normalized, type)
                    .orElseThrow(() -> e);
        }
    }

    public Category rename(CategoryId id, String name) {
        Category category = get(id);
        String normalized = normalizeName(name);

        categoryRepository.findByNameIgnoreCaseAndType(normalized, category.getType())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateCategoryNameException(normalized, category.getType());
                });

        category.updateName(normalized);
        return categoryRepository.save(category);
    }

    public void delete(CategoryId id) {
        get(id);

        long transactionCount = transactionRepository.countByCategoryId(id);
        if (transactionCount > 0) {
            String plural = transactionCount == 1 ? "transação" : "transações";
            throw new ConflictException(
                    "Categoria em uso por " + transactionCount + " " + plural + " e não pode ser excluída");
        }

        categoryRepository.deleteById(id);
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Nome da categoria é obrigatório");
        }
        return name.trim();
    }

    private void requireType(TransactionType type) {
        if (type == null) {
            throw new IllegalArgumentException("Tipo da categoria é obrigatório");
        }
    }
}
