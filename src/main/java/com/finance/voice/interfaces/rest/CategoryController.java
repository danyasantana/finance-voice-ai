package com.finance.voice.interfaces.rest;

import com.finance.voice.application.category.CategoryService;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionType;
import com.finance.voice.interfaces.rest.dto.CategoryRequest;
import com.finance.voice.interfaces.rest.dto.CategoryResponse;
import com.finance.voice.interfaces.rest.dto.CategoryUpdateRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private static final Logger log = LoggerFactory.getLogger(CategoryController.class);

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> list(
            @RequestParam(name = "type", required = false) String type) {
        log.debug("Listing categories (type={})", type);

        List<CategoryResponse> categories = categoryService.list(parseType(type)).stream()
                .map(CategoryResponse::from)
                .toList();

        return ResponseEntity.ok(categories);
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryRequest request) {
        log.debug("Creating category of type {}", request.type());

        Category category = categoryService.create(request.name(), parseRequiredType(request.type()));
        return ResponseEntity.status(HttpStatus.CREATED).body(CategoryResponse.from(category));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponse> rename(
            @PathVariable String id,
            @Valid @RequestBody CategoryUpdateRequest request) {
        log.debug("Renaming category {}", id);

        Category category = categoryService.rename(CategoryId.of(id), request.name());
        return ResponseEntity.ok(CategoryResponse.from(category));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        log.debug("Deleting category {}", id);

        categoryService.delete(CategoryId.of(id));
        return ResponseEntity.noContent().build();
    }

    private TransactionType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        return TransactionType.fromCode(type);
    }

    private TransactionType parseRequiredType(String type) {
        TransactionType parsed = parseType(type);
        if (parsed == null) {
            throw new IllegalArgumentException("Tipo da categoria é obrigatório");
        }
        return parsed;
    }
}
