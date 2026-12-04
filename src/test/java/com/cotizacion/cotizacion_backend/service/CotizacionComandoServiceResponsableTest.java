package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.entity.Cotizacion;
import com.cotizacion.cotizacion_backend.entity.HistorialEstadosCotizacion;
import com.cotizacion.cotizacion_backend.entity.HistorialEstadosCotizacion.EstadoCotizacion;
import com.cotizacion.cotizacion_backend.entity.Usuario;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
import com.cotizacion.cotizacion_backend.repository.HistorialEstadosCotizacionRepository;
import com.cotizacion.cotizacion_backend.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * La empresa es pequena y los asesores comparten la cartera: cuando alguien modifica una
 * cotizacion, queda asignada a esa persona y se deja una fila en historial_estados_cotizacion.
 * Es la traza pedida por el usuario.
 */
@ExtendWith(MockitoExtension.class)
class CotizacionComandoServiceResponsableTest {

    @Mock private CotizacionRepository cotizacionRepo;
    @Mock private UsuarioRepository usuarioRepo;
    @Mock private HistorialEstadosCotizacionRepository historialRepo;

    @InjectMocks private CotizacionComandoService service;

    @Test
    void cancelarAsignaLaCotizacionAlUsuarioQueCancela() {
        Cotizacion cotizacion = cotizacionDe(usuario(10));
        when(cotizacionRepo.findById(9)).thenReturn(Optional.of(cotizacion));
        when(usuarioRepo.findById(42L)).thenReturn(Optional.of(usuario(42)));

        service.cancelar(9, "cliente desistió", 42);

        assertEquals(42, cotizacion.getUsuario().getIdUsuario());
        assertEquals("RECHAZADA", cotizacion.getEstado());
        assertEquals("cliente desistió", cotizacion.getObservaciones());
        verify(cotizacionRepo).save(cotizacion);

        HistorialEstadosCotizacion historial = historialGuardado();
        assertEquals(EstadoCotizacion.Pendiente, historial.getEstadoAnterior());
        assertEquals(EstadoCotizacion.Cancelada, historial.getEstadoNuevo());
        assertEquals(42, historial.getUsuario().getIdUsuario());
        assertEquals(cotizacion, historial.getCotizacion());
    }

    @Test
    void aceptarAsignaLaCotizacionAlUsuarioQueAcepta() {
        Cotizacion cotizacion = cotizacionDe(usuario(10));
        when(cotizacionRepo.findById(9)).thenReturn(Optional.of(cotizacion));
        when(usuarioRepo.findById(42L)).thenReturn(Optional.of(usuario(42)));

        service.aceptar(9, 42);

        assertEquals(42, cotizacion.getUsuario().getIdUsuario());
        assertEquals("APROBADO", cotizacion.getEstado());
        assertEquals("Aprobada por el asesor comercial.", cotizacion.getObservaciones());
        verify(cotizacionRepo).save(cotizacion);

        HistorialEstadosCotizacion historial = historialGuardado();
        assertEquals(EstadoCotizacion.Pendiente, historial.getEstadoAnterior());
        assertEquals(EstadoCotizacion.Aceptada, historial.getEstadoNuevo());
        assertEquals(42, historial.getUsuario().getIdUsuario());
    }

    @Test
    void elSegundoAsesorQueTocaLaCotizacionQuedaComoAsignado() {
        Cotizacion cotizacion = cotizacionDe(usuario(10));
        when(cotizacionRepo.findById(9)).thenReturn(Optional.of(cotizacion));
        when(usuarioRepo.findById(42L)).thenReturn(Optional.of(usuario(42)));
        when(usuarioRepo.findById(43L)).thenReturn(Optional.of(usuario(43)));

        service.cancelar(9, "primero", 42);
        service.aceptar(9, 43);

        assertEquals(43, cotizacion.getUsuario().getIdUsuario());
        verify(historialRepo).save(org.mockito.ArgumentMatchers.argThat(
                h -> h.getUsuario().getIdUsuario().equals(43)));
        verify(historialRepo).save(org.mockito.ArgumentMatchers.argThat(
                h -> h.getUsuario().getIdUsuario().equals(42)));
    }

    @Test
    void unUsuarioInexistenteNoDejaLaCotizacionConUnAsesorFalso() {
        Cotizacion cotizacion = cotizacionDe(usuario(10));
        when(cotizacionRepo.findById(9)).thenReturn(Optional.of(cotizacion));
        when(usuarioRepo.findById(404L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.aceptar(9, 404));

        assertEquals("Usuario no encontrado", ex.getMessage());
        assertEquals(10, cotizacion.getUsuario().getIdUsuario());
        verify(historialRepo, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void noSePuedeRechazarUnaCotizacionYaRechazada() {
        Cotizacion cotizacion = cotizacionDe(usuario(10));
        cotizacion.setEstado("RECHAZADA");
        when(cotizacionRepo.findById(9)).thenReturn(Optional.of(cotizacion));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.cancelar(9, "otra vez", 42));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("RECHAZADA", cotizacion.getEstado());
        assertEquals(10, cotizacion.getUsuario().getIdUsuario());
        verify(cotizacionRepo, never()).save(any());
        verify(historialRepo, never()).save(any());
    }

    @Test
    void noSePuedeRechazarUnaCotizacionAprobada() {
        Cotizacion cotizacion = cotizacionDe(usuario(10));
        cotizacion.setEstado("APROBADO");
        when(cotizacionRepo.findById(9)).thenReturn(Optional.of(cotizacion));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.cancelar(9, "me arrepentí", 42));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("APROBADO", cotizacion.getEstado());
        verify(cotizacionRepo, never()).save(any());
        verify(historialRepo, never()).save(any());
    }

    private HistorialEstadosCotizacion historialGuardado() {
        ArgumentCaptor<HistorialEstadosCotizacion> captor =
                ArgumentCaptor.forClass(HistorialEstadosCotizacion.class);
        verify(historialRepo).save(captor.capture());
        return captor.getValue();
    }

    private Cotizacion cotizacionDe(Usuario usuario) {
        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setEstado("Pendiente");
        cotizacion.setUsuario(usuario);
        return cotizacion;
    }

    private Usuario usuario(Integer id) {
        return Usuario.builder().idUsuario(id).username("usuario-" + id).build();
    }
}
