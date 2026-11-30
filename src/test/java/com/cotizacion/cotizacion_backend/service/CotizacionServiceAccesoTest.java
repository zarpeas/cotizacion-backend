package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.CotizacionResponseDTO;
import com.cotizacion.cotizacion_backend.dto.MuebleInputDTO;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CotizacionServiceAccesoTest {

    @Mock private CotizacionConsultaService consulta;
    @Mock private CotizacionComandoService comando;
    @Mock private CotizacionCalculoService calculo;
    @Mock private CotizacionRepository cotizacionRepo;

    @InjectMocks private CotizacionService service;

    @Test
    void usaElIdDelPrincipalAutenticadoParaGuardar() {
        MuebleInputDTO input = new MuebleInputDTO();
        CotizacionResponseDTO esperada = CotizacionResponseDTO.builder().build();
        when(comando.guardar(input, 7, 42)).thenReturn(esperada);

        assertEquals(esperada, service.procesarYGuardarCotizacion(input, 7, principal(42, "ASESOR")));

        verify(comando).guardar(input, 7, 42);
    }

    @Test
    void bloqueaLaActualizacionDeUnaCotizacionAjena() {
        MuebleInputDTO input = new MuebleInputDTO();
        when(cotizacionRepo.existsByIdCotizacionAndUsuario_IdUsuario(9, 42)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.actualizarCotizacion(9, input, principal(42, "ASESOR")));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(comando);
    }

    @Test
    void elAdminPuedeActualizarCualquierCotizacion() {
        MuebleInputDTO input = new MuebleInputDTO();
        CotizacionResponseDTO esperada = CotizacionResponseDTO.builder().build();
        when(comando.actualizar(9, input)).thenReturn(esperada);

        assertEquals(esperada, service.actualizarCotizacion(9, input, principal(1, "ADMIN")));

        verify(cotizacionRepo, never()).existsByIdCotizacionAndUsuario_IdUsuario(any(), any());
        verify(comando).actualizar(9, input);
    }

    @Test
    void elListadoDelAsesorSeFiltraPorSuUsuario() {
        Pageable pageable = PageRequest.of(0, 6);
        when(consulta.listarCotizaciones(null, null, pageable, 42)).thenReturn(Page.empty());

        service.listarCotizaciones(null, null, pageable, principal(42, "ASESOR"));

        verify(consulta).listarCotizaciones(null, null, pageable, 42);
    }

    @Test
    void elListadoDelAdminNoSeFiltraPorUsuario() {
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
