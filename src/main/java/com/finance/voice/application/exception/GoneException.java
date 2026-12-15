package com.finance.voice.application.exception;

/**
 * Recurso que existiu mas não está mais disponível (ex.: ação pendente expirada).
 * Mapeado para HTTP 410 na borda REST.
 */
public class GoneException extends RuntimeException {

    public GoneException(String message) {
        super(message);
    }
}
