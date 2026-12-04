package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.CotizacionDetalleDTO;
import com.cotizacion.cotizacion_backend.dto.CotizacionReestimacionDTO;
import com.cotizacion.cotizacion_backend.dto.CotizacionResponseDTO;
import com.cotizacion.cotizacion_backend.dto.MuebleInputDTO;
import com.cotizacion.cotizacion_backend.entity.ReglasMarkup;
import com.cotizacion.cotizacion_backend.entity.Usuario;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
import com.cotizacion.cotizacion_backend.security.AppUserPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CotizacionServiceAccesoTest {

    @Mock private CotizacionConsultaService consulta;
    @Mock private CotizacionComandoService comando;
    @Mock private CotizacionCalculoService calculo;
    @Mock private PrediccionSesionService prediccionSesion;
    @Mock private CotizacionRepository cotizacionRepo;

    @InjectMocks private CotizacionService service;

    @Test
    void usaElIdDelPrincipalAutenticadoParaGuardar() {
        MuebleInputDTO input = new MuebleInputDTO();
        CotizacionCalculoService.Resultado resultado = resultado();
        CotizacionResponseDTO esperada = CotizacionResponseDTO.builder().build();
        when(prediccionSesion.obtener(input)).thenReturn(resultado);
        when(comando.guardar(input, 7, 42, resultado)).thenReturn(esperada);

        assertEquals(esperada, service.procesarYGuardarCotizacion(input, 7, principal(42, "ASESOR")));

        verify(comando).guardar(input, 7, 42, resultado);
        verify(prediccionSesion).limpiar();
    }

    @Test
    void predecirGuardaLaUnicaPrediccionEnLaSesion() {
        MuebleInputDTO input = new MuebleInputDTO();
        CotizacionCalculoService.Resultado resultado = resultado();
        CotizacionResponseDTO esperada = CotizacionResponseDTO.builder().build();
        when(calculo.calcular(input, true)).thenReturn(resultado);
        when(calculo.respuesta(resultado)).thenReturn(esperada);

        assertEquals(esperada, service.procesarCotizacion(input));

        verify(calculo).calcular(input, true);
        verify(calculo, never()).calcular(input, false);
        verify(prediccionSesion).guardar(input, resultado);
    }

    @Test
    void confirmarSinPrediccionPreviaFallaSinLlamarAlMl() {
        MuebleInputDTO input = new MuebleInputDTO();
        when(prediccionSesion.obtener(input))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "sin predicción"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.procesarYGuardarCotizacion(input, 7, principal(42, "ASESOR")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(comando, calculo);
        verify(prediccionSesion, never()).limpiar();
    }

    private CotizacionCalculoService.Resultado resultado() {
        return new CotizacionCalculoService.Resultado(null, null, null, null, null,
                ReglasMarkup.builder().markup(new BigDecimal("2.50")).build(), null, 1, 1,
                BigDecimal.valueOf(100000), BigDecimal.valueOf(250000));
    }

    @Test
    void elAsesorPuedeActualizarUnaCotizacionDeOtroAsesor() {
        MuebleInputDTO input = new MuebleInputDTO();
        CotizacionResponseDTO esperada = CotizacionResponseDTO.builder().build();
        when(cotizacionRepo.existsById(9)).thenReturn(true);
        when(comando.actualizar(9, input, 42)).thenReturn(esperada);

        assertEquals(esperada, service.actualizarCotizacion(9, input, principal(42, "ASESOR")));

        verify(comando).actualizar(9, input, 42);
    }

    @Test
    void elAsesorPuedeVerElDetalleDeUnaCotizacionDeOtroAsesor() {
        CotizacionDetalleDTO esperada = CotizacionDetalleDTO.builder().build();
        when(cotizacionRepo.existsById(9)).thenReturn(true);
        when(consulta.obtenerCotizacionDetalle(9)).thenReturn(esperada);

        assertEquals(esperada, service.obtenerCotizacionDetalle(9, principal(42, "ASESOR")));

        verify(consulta).obtenerCotizacionDetalle(9);
    }

    @Test
    void unaCotizacionInexistenteSeInformaComo404() {
        when(cotizacionRepo.existsById(404)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.obtenerCotizacionDetalle(404, principal(42, "ASESOR")));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(consulta);
    }

    @Test
    void elAsesorPuedeCancelarUnaCotizacionDeOtroAsesor() {
        when(cotizacionRepo.existsById(9)).thenReturn(true);

        service.cancelarCotizacion(9, "cliente desistió", principal(42, "ASESOR"));

        verify(comando).cancelar(9, "cliente desistió", 42);
    }

    @Test
    void aceptarRegistraAlUsuarioQueAcepta() {
        service.aceptarCotizacion(9, principal(42, "ASESOR"));

        verify(comando).aceptar(9, 42);
    }

    @Test
    void elAsesorPuedeReestimarUnaCotizacionDeOtroAsesor() {
        CotizacionReestimacionDTO input = new CotizacionReestimacionDTO();
        CotizacionDetalleDTO esperada = CotizacionDetalleDTO.builder().build();
        when(cotizacionRepo.existsById(9)).thenReturn(true);
        when(comando.reestimar(9, input, 42)).thenReturn(esperada);

        assertEquals(esperada, service.reestimarCotizacion(9, input, principal(42, "ASESOR")));

        verify(comando).reestimar(9, input, 42);
    }

    @Test
    void elAdminTambienPuedeActualizarCualquierCotizacion() {
        MuebleInputDTO input = new MuebleInputDTO();
        CotizacionResponseDTO esperada = CotizacionResponseDTO.builder().build();
        when(cotizacionRepo.existsById(9)).thenReturn(true);
        when(comando.actualizar(9, input, 1)).thenReturn(esperada);

        assertEquals(esperada, service.actualizarCotizacion(9, input, principal(1, "ADMIN")));

        verify(comando).actualizar(9, input, 1);
    }

    @Test
    void elListadoMuestraLasCotizacionesDeTodosLosAsesores() {
        Pageable pageable = PageRequest.of(0, 6);
        when(consulta.listarCotizaciones(null, null, pageable, null)).thenReturn(Page.empty());

        service.listarCotizaciones(null, null, pageable, principal(42, "ASESOR"));

        verify(consulta).listarCotizaciones(null, null, pageable, null);
    }

    @Test
    void elListadoDelAdminTampocoSeFiltraPorUsuario() {
        Pageable pageable = PageRequest.of(0, 6);
        when(consulta.listarCotizaciones(null, null, pageable, null)).thenReturn(Page.empty());

        service.listarCotizaciones(null, null, pageable, principal(1, "ADMIN"));

        verify(consulta).listarCotizaciones(null, null, pageable, null);
    }

    private AppUserPrincipal principal(Integer id, String rol) {
        Usuario usuario = Usuario.builder()
                .idUsuario(id)
                .username("usuario-" + id)
                .passwordHash("hash")
                .nombres("Usuario")
                .apellidos("Prueba")
                .rol(rol)
                .estado(true)
                .build();
        return new AppUserPrincipal(usuario);
    }
}
