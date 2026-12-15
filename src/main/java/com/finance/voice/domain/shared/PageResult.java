package com.finance.voice.domain.shared;

import java.util.List;

/**
 * Resultado paginado genérico, independente de framework.
 */
public record PageResult<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public PageResult {
        content = List.copyOf(content);
    }

    public static <T> PageResult<T> of(List<T> content, int page, int size, long totalElements) {
        int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalElements / (double) size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }
}
