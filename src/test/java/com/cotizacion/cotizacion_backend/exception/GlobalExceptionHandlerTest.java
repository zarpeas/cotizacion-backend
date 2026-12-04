package com.cotizacion.cotizacion_backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void runtimeExceptionIsReportedAsServerErrorWithoutLeakingDetails() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleRuntime(new RuntimeException("secreto-interno-de-la-base"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertFalse(String.valueOf(response.getBody().get("message")).contains("secreto-interno-de-la-base"));
        assertEquals("Ocurrió un error inesperado. Intenta nuevamente o contacta al administrador.",
                response.getBody().get("message"));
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

    @Test
    void reglaDeNegocioLlegaAlUsuarioConSuMensajeYStatus() {
        ResponseEntity<Map<String, Object>> response = handler.handleReglaNegocio(
                new ReglaNegocioException(HttpStatus.CONFLICT,
                        "Ya existe un cliente con ese documento RUT"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Ya existe un cliente con ese documento RUT", response.getBody().get("message"));
    }

    @Test
    void reglaDeNegocioSinStatusExplicitoRespondeBadRequest() {
        ResponseEntity<Map<String, Object>> response = handler.handleReglaNegocio(
                new ReglaNegocioException("La razón social es obligatoria"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("La razón social es obligatoria", response.getBody().get("message"));
    }

    @Test
    void validacionDevuelveElMensajeDelCampo() throws Exception {
        Formulario formulario = new Formulario();
        BindingResult resultado = new BeanPropertyBindingResult(formulario, "formulario");
        resultado.rejectValue("nombre", "NotBlank", "El nombre es obligatorio");
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(
                new MethodParameter(Object.class.getMethod("toString"), -1), resultado);

        ResponseEntity<Map<String, Object>> response = handler.handleValidation(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("El nombre es obligatorio", response.getBody().get("message"));
    }

    @Test
    void cuerpoIlegibleSeReportaComoBadRequestYNoComoErrorDelServidor() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleUnreadableBody(new org.springframework.http.converter.HttpMessageNotReadableException(
                        "JSON inválido", new org.springframework.mock.http.MockHttpInputMessage(new byte[0])));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("El contenido de la solicitud no es válido.", response.getBody().get("message"));
    }

    static class Formulario {
        private String nombre;

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }
    }
}
