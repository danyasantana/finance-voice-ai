package com.finance.voice.interfaces.rest;

import com.finance.voice.interfaces.rest.dto.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldMapMissingRouteToNotFound() {
        ResponseEntity<?> response = handler.handleMissingRoute(
                new NoResourceFoundException(HttpMethod.POST, "api/v1/voice/text-to-speech"));

        assertEquals(404, response.getStatusCode().value());
    }

    @Test
    void shouldMapUnsupportedMethodToMethodNotAllowed() {
        ResponseEntity<?> response = handler.handleMethodNotSupported(
                new HttpRequestMethodNotSupportedException("PATCH"));

        assertEquals(405, response.getStatusCode().value());
    }

    @Test
    void shouldNotExposeInternalExceptionMessageOnInternalError() {
        ResponseEntity<ErrorResponse> response = handler.handleGeneral(
                new IllegalStateException("jdbc:postgresql://host-interno:5432 falha com senha=segredo"));

        assertEquals(500, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Erro interno", response.getBody().message());
        assertEquals("Ocorreu um erro inesperado. Tente novamente.", response.getBody().details());
    }
}
