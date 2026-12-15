package com.finance.voice.infrastructure.persistence.jpa;

import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.application.exception.DuplicateCategoryNameException;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.category.CategoryRepository;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@ConditionalOnProperty(name = "app.persistence", havingValue = "jpa", matchIfMissing = true)
public class CategoryJpaAdapter implements CategoryRepository {

    private final CategoryJpaRepository repository;

    public CategoryJpaAdapter(CategoryJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public Category save(Category category) {
        CategoryJpaEntity entity = repository.findById(category.getId().value())
                .map(existing -> {
                    existing.update(category.getName(), category.getType());
                    return existing;
                })
                .orElseGet(() -> new CategoryJpaEntity(
                        category.getId().value(), category.getName(), category.getType()));

        try {
            return toDomain(repository.saveAndFlush(entity));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateCategoryNameException(category.getName(), category.getType());
        }
    }

    @Override
    public Optional<Category> findById(CategoryId id) {
        return repository.findById(id.value()).map(this::toDomain);
    }

    @Override
    public Optional<Category> findByNameIgnoreCaseAndType(String name, TransactionType type) {
        return repository.findFirstByNameIgnoreCaseAndType(name, type).map(this::toDomain);
    }

    @Override
    public List<Category> findAll() {
        return repository.findAllByOrderByNameAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public List<Category> findByType(TransactionType type) {
        return repository.findByTypeOrderByNameAsc(type).stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public void deleteById(CategoryId id) {
        try {
            repository.deleteById(id.value());
            repository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Categoria em uso e não pode ser excluída");
        }
    }

    @Override
    public boolean existsById(CategoryId id) {
        return repository.existsById(id.value());
    }

    private Category toDomain(CategoryJpaEntity entity) {
        return Category.withId(CategoryId.of(entity.getId()), entity.getName(), entity.getType());
    }
}
