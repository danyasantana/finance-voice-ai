package com.finance.voice.interfaces.rest;

import com.finance.voice.application.transaction.TransactionCommand;
import com.finance.voice.application.transaction.TransactionService;
import com.finance.voice.application.transaction.TransactionView;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.PageResult;
import com.finance.voice.domain.shared.TransactionId;
import com.finance.voice.domain.transaction.TransactionFilter;
import com.finance.voice.domain.transaction.TransactionType;
import com.finance.voice.interfaces.rest.dto.PageResponse;
import com.finance.voice.interfaces.rest.dto.TransactionRequest;
import com.finance.voice.interfaces.rest.dto.TransactionResponse;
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

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private static final Logger log = LoggerFactory.getLogger(TransactionController.class);

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    /**
     * Lista transações.
     *
     * <p>Sem {@code page}/{@code size}, devolve um array simples (compatível com a SPA atual).
     * Com qualquer um deles, devolve o envelope paginado.</p>
     */
    @GetMapping
    public ResponseEntity<?> list(
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "to", required = false) String to,
            @RequestParam(name = "type", required = false) String type,
            @RequestParam(name = "categoryId", required = false) String categoryId,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "size", required = false) Integer size) {

        TransactionFilter filter = new TransactionFilter(
                parseDate(from, "from"),
                parseDate(to, "to"),
                parseType(type),
                parseCategoryId(categoryId),
                query
        );

        if (page == null && size == null) {
            List<TransactionResponse> content = transactionService.listAll(filter).stream()
                    .map(TransactionResponse::from)
                    .toList();
            return ResponseEntity.ok(content);
        }

        int resolvedPage = page == null ? 0 : page;
        int resolvedSize = size == null ? TransactionService.DEFAULT_PAGE_SIZE : size;

        PageResult<TransactionView> result = transactionService.list(filter, resolvedPage, resolvedSize);
        List<TransactionResponse> content = result.content().stream()
                .map(TransactionResponse::from)
                .toList();

        return ResponseEntity.ok(new PageResponse<>(
                content, result.page(), result.size(), result.totalElements(), result.totalPages()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> findById(@PathVariable String id) {
        log.debug("Finding transaction by id: {}", id);
        return ResponseEntity.ok(TransactionResponse.from(transactionService.get(TransactionId.of(id))));
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody TransactionRequest request) {
        log.debug("Creating transaction");
        TransactionView created = transactionService.create(toCommand(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionResponse.from(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> update(
            @PathVariable String id,
            @Valid @RequestBody TransactionRequest request) {
        log.debug("Updating transaction {}", id);
        TransactionView updated = transactionService.update(TransactionId.of(id), toCommand(request));
        return ResponseEntity.ok(TransactionResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        log.debug("Deleting transaction {}", id);
        transactionService.delete(TransactionId.of(id));
        return ResponseEntity.noContent().build();
    }

    private TransactionCommand toCommand(TransactionRequest request) {
        return new TransactionCommand(
                parseType(request.type()),
                request.amount(),
                request.description(),
                parseCategoryId(request.categoryId()),
                request.categoryName(),
                request.transactionDate()
        );
    }

    private TransactionType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        return TransactionType.fromCode(type);
    }

    private CategoryId parseCategoryId(String categoryId) {
        if (categoryId == null || categoryId.isBlank()) {
            return null;
        }
        return CategoryId.of(categoryId);
    }

    private LocalDate parseDate(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data inválida em '" + field + "': " + value);
        }
    }
}
