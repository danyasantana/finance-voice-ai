package com.finance.voice.interfaces.rest;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
