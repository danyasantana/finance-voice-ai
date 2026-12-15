package com.finance.voice.interfaces.rest.dto;

public record EmbeddingRequest(String query, int topK) {

    public static final int DEFAULT_TOP_K = 5;
    public static final int MAX_TOP_K = 50;

    public EmbeddingRequest {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Query must not be blank");
        }
        if (topK <= 0) {
            topK = DEFAULT_TOP_K;
        }
        topK = Math.min(topK, MAX_TOP_K);
    }
}
