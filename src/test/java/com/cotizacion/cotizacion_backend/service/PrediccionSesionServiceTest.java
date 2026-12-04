package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.MuebleInputDTO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PrediccionSesionServiceTest {

    @Test
    void reutilizaLaPrediccionParaLaMismaEntrada() {
        PrediccionSesionService service = new PrediccionSesionService(new MockHttpSession());
        MuebleInputDTO input = entrada();
        CotizacionCalculoService.Resultado resultado = resultado();

        service.guardar(input, resultado);

        assertSame(resultado, service.obtener(entrada()));
    }

    @Test
    void rechazaConfirmarSinPrediccionPrevia() {
        PrediccionSesionService service = new PrediccionSesionService(new MockHttpSession());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.obtener(entrada()));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void rechazaConfirmarSiCambioLaCantidad() {
        PrediccionSesionService service = new PrediccionSesionService(new MockHttpSession());
        service.guardar(entrada(), resultado());
        MuebleInputDTO cambiada = entrada();
        cambiada.setCantidad(2);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.obtener(cambiada));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void limpiarImpideReutilizarLaPrediccion() {
        PrediccionSesionService service = new PrediccionSesionService(new MockHttpSession());
        service.guardar(entrada(), resultado());

        service.limpiar();

        assertThrows(ResponseStatusException.class, () -> service.obtener(entrada()));
    }

    private MuebleInputDTO entrada() {
        MuebleInputDTO input = new MuebleInputDTO();
        input.setIdCategoriaProducto(1);
        input.setIdBase(1);
        input.setIdCerradura(1);
        input.setIdTipoPuerta(1);
        input.setIdEspesor(1);
        input.setAlto(180.0);
        input.setAncho(90.0);
        input.setFondo(50.0);
        input.setCantidad(1);
        input.setCantidadPuertas(1);
        input.setCantidadCasilleros(0);
        input.setCantidadBandejas(0);
        input.setTechoInclinado(false);
        input.setDivisiones(1);
        input.setIdColor(1);
        input.setCodigoFamilia("Lockers");
        return input;
    }

    private CotizacionCalculoService.Resultado resultado() {
        return new CotizacionCalculoService.Resultado(null, null, null, null, null, null, null, 1, 1,
                BigDecimal.valueOf(100000), BigDecimal.valueOf(250000));
    }
}
