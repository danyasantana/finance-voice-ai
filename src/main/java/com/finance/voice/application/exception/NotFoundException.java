package com.finance.voice.application.exception;

/**
 * Recurso inexistente. Mapeado para HTTP 404 na borda REST.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
