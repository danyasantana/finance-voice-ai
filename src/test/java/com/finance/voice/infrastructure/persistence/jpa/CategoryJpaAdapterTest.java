package com.finance.voice.infrastructure.persistence.jpa;

import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.application.exception.DuplicateCategoryNameException;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryJpaAdapterTest {

    @Mock
    private CategoryJpaRepository repository;

    @InjectMocks
    private CategoryJpaAdapter adapter;

    private CategoryJpaEntity entity(Category category) {
        return new CategoryJpaEntity(category.getId().value(), category.getName(), category.getType());
    }

    @Test
    void shouldInsertNewCategory() {
        Category category = Category.create("Alimentação", TransactionType.EXPENSE);
        when(repository.findById(category.getId().value())).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(CategoryJpaEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Category result = adapter.save(category);

        assertEquals(category.getId(), result.getId());
        assertEquals("Alimentação", result.getName());
        assertEquals(TransactionType.EXPENSE, result.getType());
    }

    @Test
    void shouldUpdateExistingCategory() {
        CategoryId id = CategoryId.generate();
        Category category = Category.withId(id, "Mercado", TransactionType.EXPENSE);
        CategoryJpaEntity existing = new CategoryJpaEntity(id.value(), "Alimentação", TransactionType.EXPENSE);

        when(repository.findById(id.value())).thenReturn(Optional.of(existing));
        when(repository.saveAndFlush(existing)).thenReturn(existing);

        Category result = adapter.save(category);

        assertEquals("Mercado", existing.getName());
        assertEquals("Mercado", result.getName());
        assertEquals(id, result.getId());
    }

    @Test
    void shouldTranslateUniqueViolationToDuplicateCategory() {
        Category category = Category.create("Alimentação", TransactionType.EXPENSE);
        when(repository.findById(category.getId().value())).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(CategoryJpaEntity.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThrows(DuplicateCategoryNameException.class, () -> adapter.save(category));
    }

    @Test
    void shouldFindByNameIgnoringCaseAndType() {
        CategoryJpaEntity entity = new CategoryJpaEntity(
                CategoryId.generate().value(), "Alimentação", TransactionType.EXPENSE);
        when(repository.findFirstByNameIgnoreCaseAndType("alimentação", TransactionType.EXPENSE))
                .thenReturn(Optional.of(entity));

        Optional<Category> result = adapter.findByNameIgnoreCaseAndType("alimentação", TransactionType.EXPENSE);

        assertTrue(result.isPresent());
        assertEquals("Alimentação", result.get().getName());
    }

    @Test
    void shouldListCategoriesOrdered() {
        CategoryJpaEntity first = new CategoryJpaEntity(
                CategoryId.generate().value(), "Alimentação", TransactionType.EXPENSE);
        CategoryJpaEntity second = new CategoryJpaEntity(
                CategoryId.generate().value(), "Salário", TransactionType.INCOME);
        when(repository.findAllByOrderByNameAsc()).thenReturn(List.of(first, second));

        List<Category> result = adapter.findAll();

        assertEquals(List.of("Alimentação", "Salário"), result.stream().map(Category::getName).toList());
    }

    @Test
    void shouldTranslateDeleteViolationToConflict() {
        CategoryId id = CategoryId.generate();
        org.mockito.Mockito.doThrow(new DataIntegrityViolationException("fk"))
                .when(repository).flush();

        assertThrows(ConflictException.class, () -> adapter.deleteById(id));
    }

    @Test
    void shouldCheckExistence() {
        CategoryId id = CategoryId.generate();
        when(repository.existsById(id.value())).thenReturn(true);

        assertTrue(adapter.existsById(id));
        verify(repository).existsById(id.value());
    }
}
