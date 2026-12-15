package com.finance.voice.interfaces.rest;

import com.finance.voice.application.category.CategoryService;
import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.application.exception.DuplicateCategoryNameException;
import com.finance.voice.application.exception.NotFoundException;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    private Category category() {
        return Category.withId(CategoryId.generate(), "Alimentação", TransactionType.EXPENSE);
    }

    @Test
    void shouldListCategories() throws Exception {
        Category category = category();
        when(categoryService.list(null)).thenReturn(List.of(category));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(category.getId().toString()))
                .andExpect(jsonPath("$[0].name").value("Alimentação"))
                .andExpect(jsonPath("$[0].type").value("EXPENSE"));
    }

    @Test
    void shouldListCategoriesFilteredByType() throws Exception {
        Category category = category();
        when(categoryService.list(TransactionType.EXPENSE)).thenReturn(List.of(category));

        mockMvc.perform(get("/api/v1/categories").param("type", "EXPENSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("EXPENSE"));
    }

    @Test
    void shouldRejectInvalidTypeFilter() throws Exception {
        mockMvc.perform(get("/api/v1/categories").param("type", "INVALID"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(categoryService);
    }

    @Test
    void shouldCreateCategory() throws Exception {
        Category category = category();
        when(categoryService.create("Alimentação", TransactionType.EXPENSE)).thenReturn(category);

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Alimentação", "type": "EXPENSE"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Alimentação"))
                .andExpect(jsonPath("$.type").value("EXPENSE"));
    }

    @Test
    void shouldRejectBlankNameOnCreate() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "   ", "type": "EXPENSE"}
                                """))
                .andExpect(status().isBadRequest());

        verify(categoryService, never()).create(any(), any());
    }

    @Test
    void shouldRejectInvalidTypeOnCreate() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Alimentação", "type": "INVALID"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(categoryService);
    }

    @Test
    void shouldReturnConflictWhenCategoryNameAlreadyExists() throws Exception {
        when(categoryService.create("Alimentação", TransactionType.EXPENSE))
                .thenThrow(new DuplicateCategoryNameException("Alimentação", TransactionType.EXPENSE));

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Alimentação", "type": "EXPENSE"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Conflito"));
    }

    @Test
    void shouldRenameCategory() throws Exception {
        CategoryId id = CategoryId.generate();
        Category category = Category.withId(id, "Alimentação", TransactionType.EXPENSE);
        when(categoryService.rename(id, "Mercado")).thenReturn(category);

        mockMvc.perform(put("/api/v1/categories/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Mercado"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturnNotFoundWhenRenamingMissingCategory() throws Exception {
        CategoryId id = CategoryId.generate();
        when(categoryService.rename(id, "Mercado"))
                .thenThrow(new NotFoundException("Categoria não encontrada: " + id));

        mockMvc.perform(put("/api/v1/categories/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Mercado"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Recurso não encontrado"));
    }

    @Test
    void shouldDeleteCategory() throws Exception {
        CategoryId id = CategoryId.generate();

        mockMvc.perform(delete("/api/v1/categories/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturnConflictWhenDeletingCategoryInUse() throws Exception {
        CategoryId id = CategoryId.generate();
        doThrow(new ConflictException("Categoria em uso"))
                .when(categoryService).delete(id);

        mockMvc.perform(delete("/api/v1/categories/{id}", id))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldRejectMalformedCategoryId() throws Exception {
        mockMvc.perform(delete("/api/v1/categories/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }
}
