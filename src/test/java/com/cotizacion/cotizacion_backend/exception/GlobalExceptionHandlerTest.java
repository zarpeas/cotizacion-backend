package com.cotizacion.cotizacion_backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void runtimeExceptionDetailsAreNotReturnedToTheClient() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleRuntime(new RuntimeException("secreto-interno-de-la-base"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertFalse(String.valueOf(response.getBody().get("message")).contains("secreto-interno-de-la-base"));
    }

    @Test
    void responseStatusExceptionKeepsItsStatusCode() {
        ResponseEntity<Map<String, Object>> response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.FORBIDDEN, "No tiene acceso a esta cotización"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("No tiene acceso a esta cotización", response.getBody().get("message"));
    }

    @Test
    void authenticationFailureReturnsUnauthorizedWithAClearMessage() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleAuthentication(new BadCredentialsException("Bad credentials"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Usuario o contraseña incorrectos", response.getBody().get("message"));
        assertFalse(String.valueOf(response.getBody().get("message")).contains("Bad credentials"));
    }
}
