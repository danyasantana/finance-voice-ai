package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.domain.category.Category;

public record CategoryResponse(String id, String name, String type) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId().toString(),
                category.getName(),
                category.getType().getCode()
        );
    }
}
