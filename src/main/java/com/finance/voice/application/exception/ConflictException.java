package com.finance.voice.application.exception;

/**
 * Conflito com o estado atual do recurso. Mapeado para HTTP 409 na borda REST.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
