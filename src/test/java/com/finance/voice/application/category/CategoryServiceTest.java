package com.finance.voice.application.category;

import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.application.exception.DuplicateCategoryNameException;
import com.finance.voice.application.exception.NotFoundException;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.category.CategoryRepository;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionRepository;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private CategoryService categoryService;

    private Category category(String name, TransactionType type) {
        return Category.create(name, type);
    }

    @Test
    void shouldListAllCategoriesWhenTypeIsNull() {
        Category alimentacao = category("Alimentação", TransactionType.EXPENSE);
        when(categoryRepository.findAll()).thenReturn(List.of(alimentacao));

        List<Category> result = categoryService.list(null);

        assertEquals(List.of(alimentacao), result);
        verify(categoryRepository, never()).findByType(any());
    }

    @Test
    void shouldListCategoriesByType() {
        Category salario = category("Salário", TransactionType.INCOME);
        when(categoryRepository.findByType(TransactionType.INCOME)).thenReturn(List.of(salario));

        List<Category> result = categoryService.list(TransactionType.INCOME);

        assertEquals(List.of(salario), result);
    }

    @Test
    void shouldCreateCategoryWithTrimmedName() {
        when(categoryRepository.findByNameIgnoreCaseAndType("Alimentação", TransactionType.EXPENSE))
                .thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Category created = categoryService.create("  Alimentação  ", TransactionType.EXPENSE);

        assertEquals("Alimentação", created.getName());
        assertEquals(TransactionType.EXPENSE, created.getType());
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void shouldRejectDuplicateCategoryOnCreate() {
        when(categoryRepository.findByNameIgnoreCaseAndType("alimentação", TransactionType.EXPENSE))
                .thenReturn(Optional.of(category("Alimentação", TransactionType.EXPENSE)));

        assertThrows(DuplicateCategoryNameException.class,
                () -> categoryService.create("alimentação", TransactionType.EXPENSE));
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void shouldRejectBlankNameOnCreate() {
        assertThrows(IllegalArgumentException.class,
                () -> categoryService.create("   ", TransactionType.EXPENSE));
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void shouldRejectNullTypeOnCreate() {
        assertThrows(IllegalArgumentException.class,
                () -> categoryService.create("Alimentação", null));
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void shouldGetCategoryById() {
        CategoryId id = CategoryId.generate();
        Category category = Category.withId(id, "Alimentação", TransactionType.EXPENSE);
        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));

        assertEquals(category, categoryService.get(id));
    }

    @Test
    void shouldThrowWhenCategoryNotFound() {
        CategoryId id = CategoryId.generate();
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> categoryService.get(id));
    }

    @Test
    void shouldReturnCategoryName() {
        CategoryId id = CategoryId.generate();
        when(categoryRepository.findById(id))
                .thenReturn(Optional.of(Category.withId(id, "Lazer", TransactionType.EXPENSE)));

        assertEquals(Optional.of("Lazer"), categoryService.nameOf(id));
    }

    @Test
    void shouldReturnEmptyNameWhenCategoryDoesNotExist() {
        CategoryId id = CategoryId.generate();
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertTrue(categoryService.nameOf(id).isEmpty());
    }

    @Test
    void shouldRenameCategory() {
        CategoryId id = CategoryId.generate();
        Category category = Category.withId(id, "Food", TransactionType.EXPENSE);
        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));
        when(categoryRepository.findByNameIgnoreCaseAndType("Alimentação", TransactionType.EXPENSE))
                .thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Category renamed = categoryService.rename(id, "  Alimentação  ");

        assertEquals("Alimentação", renamed.getName());
        verify(categoryRepository).save(category);
    }

    @Test
    void shouldAllowRenamingToSameNameWithDifferentCase() {
        CategoryId id = CategoryId.generate();
        Category category = Category.withId(id, "Alimentação", TransactionType.EXPENSE);
        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));
        when(categoryRepository.findByNameIgnoreCaseAndType("alimentação", TransactionType.EXPENSE))
                .thenReturn(Optional.of(category));
        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Category renamed = categoryService.rename(id, "alimentação");

        assertEquals("alimentação", renamed.getName());
    }

    @Test
    void shouldRejectRenameToExistingName() {
        CategoryId id = CategoryId.generate();
        CategoryId otherId = CategoryId.generate();
        Category category = Category.withId(id, "Food", TransactionType.EXPENSE);
        Category other = Category.withId(otherId, "Alimentação", TransactionType.EXPENSE);
        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));
        when(categoryRepository.findByNameIgnoreCaseAndType("Alimentação", TransactionType.EXPENSE))
                .thenReturn(Optional.of(other));

        assertThrows(DuplicateCategoryNameException.class,
                () -> categoryService.rename(id, "Alimentação"));
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenRenamingMissingCategory() {
        CategoryId id = CategoryId.generate();
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> categoryService.rename(id, "Nova"));
    }

    @Test
    void shouldDeleteUnusedCategory() {
        CategoryId id = CategoryId.generate();
        when(categoryRepository.findById(id))
                .thenReturn(Optional.of(Category.withId(id, "Lazer", TransactionType.EXPENSE)));
        when(transactionRepository.countByCategoryId(id)).thenReturn(0L);

        categoryService.delete(id);

        verify(categoryRepository).deleteById(id);
    }

    @Test
    void shouldBlockDeleteWhenCategoryIsInUse() {
        CategoryId id = CategoryId.generate();
        when(categoryRepository.findById(id))
                .thenReturn(Optional.of(Category.withId(id, "Lazer", TransactionType.EXPENSE)));
        when(transactionRepository.countByCategoryId(id)).thenReturn(3L);

        ConflictException exception = assertThrows(ConflictException.class, () -> categoryService.delete(id));

        assertTrue(exception.getMessage().contains("3 transações"));
        verify(categoryRepository, never()).deleteById(any());
    }

    @Test
    void shouldThrowWhenDeletingMissingCategory() {
        CategoryId id = CategoryId.generate();
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> categoryService.delete(id));
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void shouldReturnExistingCategoryOnFindOrCreate() {
        Category category = category("Alimentação", TransactionType.EXPENSE);
        when(categoryRepository.findByNameIgnoreCaseAndType("alimentação", TransactionType.EXPENSE))
                .thenReturn(Optional.of(category));

        assertSame(category, categoryService.findOrCreate("alimentação", TransactionType.EXPENSE));
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void shouldCreateCategoryWhenFindOrCreateDoesNotFindIt() {
        when(categoryRepository.findByNameIgnoreCaseAndType("Alimentação", TransactionType.EXPENSE))
                .thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Category created = categoryService.findOrCreate("Alimentação", TransactionType.EXPENSE);

        assertEquals("Alimentação", created.getName());
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void shouldReloadCategoryWhenFindOrCreateLosesRace() {
        Category existing = category("Alimentação", TransactionType.EXPENSE);
        when(categoryRepository.findByNameIgnoreCaseAndType("Alimentação", TransactionType.EXPENSE))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existing));
        when(categoryRepository.save(any(Category.class)))
                .thenThrow(new DuplicateCategoryNameException("Alimentação", TransactionType.EXPENSE));

        assertSame(existing, categoryService.findOrCreate("Alimentação", TransactionType.EXPENSE));
    }
}
