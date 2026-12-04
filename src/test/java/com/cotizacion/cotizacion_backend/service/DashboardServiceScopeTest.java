package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.DashboardStatsDTO;
import com.cotizacion.cotizacion_backend.entity.Usuario;
import com.cotizacion.cotizacion_backend.repository.ClienteRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionDetalleRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
import com.cotizacion.cotizacion_backend.security.AppUserPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * El inicio del asesor debe mostrar solo sus propios indicadores.
 * La regla la impone CotizacionService: el asesor no puede leer cotizaciones ajenas.
 */
@ExtendWith(MockitoExtension.class)
class DashboardServiceScopeTest {

    @Mock private ClienteRepository clienteRepo;
    @Mock private CotizacionRepository cotizacionRepo;
    @Mock private CotizacionDetalleRepository detalleRepo;

    @InjectMocks private DashboardService service;

    @Test
    void elAsesorSoloCuentaSusPropiasCotizaciones() {
        when(clienteRepo.count()).thenReturn(10L);
        when(cotizacionRepo.countByUsuario_IdUsuario(42)).thenReturn(3L);
        when(cotizacionRepo.countCotizacionesMesActualPorUsuario(42)).thenReturn(1L);
        when(detalleRepo.sumPrecioSugeridoPorUsuario(42)).thenReturn(300.0);
        when(detalleRepo.avgPrecioSugeridoPorUsuario(42)).thenReturn(100.0);
        when(cotizacionRepo.getEvolucionUltimos6MesesPorUsuario(42)).thenReturn(List.of());
        when(detalleRepo.getDistribucionPorFamiliaPorUsuario(42)).thenReturn(List.of());
        when(cotizacionRepo.findTop5ByUsuario_IdUsuarioOrderByIdCotizacionDesc(42)).thenReturn(List.of());

        DashboardStatsDTO stats = service.obtenerEstadisticas(principal(42, "ASESOR"));

        assertEquals(3L, stats.getTotalCotizaciones());
        assertEquals(1L, stats.getCotizacionesMes());
        assertEquals(300.0, stats.getIngresosProyectados());
        assertEquals(100.0, stats.getPrecioPromedio());

        verify(cotizacionRepo).countByUsuario_IdUsuario(42);
        verify(cotizacionRepo, never()).count();
        verify(cotizacionRepo, never()).countCotizacionesMesActual();
        verify(cotizacionRepo, never()).findTop5ByOrderByIdCotizacionDesc();
        verify(cotizacionRepo, never()).getEvolucionUltimos6Meses();
        verify(detalleRepo, never()).sumPrecioSugerido();
        verify(detalleRepo, never()).avgPrecioSugerido();
        verify(detalleRepo, never()).getDistribucionPorFamilia();
    }

    @Test
    void elAdminSigueViendoLosTotalesGlobales() {
        when(clienteRepo.count()).thenReturn(10L);
        when(cotizacionRepo.count()).thenReturn(25L);
        when(cotizacionRepo.countCotizacionesMesActual()).thenReturn(4L);
        when(detalleRepo.sumPrecioSugerido()).thenReturn(5000.0);
        when(detalleRepo.avgPrecioSugerido()).thenReturn(200.0);
        when(cotizacionRepo.getEvolucionUltimos6Meses()).thenReturn(List.of());
        when(detalleRepo.getDistribucionPorFamilia()).thenReturn(List.of());
        when(cotizacionRepo.findTop5ByOrderByIdCotizacionDesc()).thenReturn(List.of());

        DashboardStatsDTO stats = service.obtenerEstadisticas(principal(1, "ADMIN"));

        assertEquals(25L, stats.getTotalCotizaciones());
        assertEquals(5000.0, stats.getIngresosProyectados());

        verify(cotizacionRepo).count();
        verify(cotizacionRepo, never()).countByUsuario_IdUsuario(any());
        verify(detalleRepo).sumPrecioSugerido();
        verify(detalleRepo, never()).sumPrecioSugeridoPorUsuario(any());
    }

    @Test
    void elRolEnMinusculasDesdeLaBaseTodaviaSeTrataComoAdmin() {
        when(clienteRepo.count()).thenReturn(10L);
        when(cotizacionRepo.count()).thenReturn(7L);
        when(cotizacionRepo.countCotizacionesMesActual()).thenReturn(2L);
        when(detalleRepo.sumPrecioSugerido()).thenReturn(700.0);
        when(detalleRepo.avgPrecioSugerido()).thenReturn(100.0);
        when(cotizacionRepo.getEvolucionUltimos6Meses()).thenReturn(List.of());
        when(detalleRepo.getDistribucionPorFamilia()).thenReturn(List.of());
        when(cotizacionRepo.findTop5ByOrderByIdCotizacionDesc()).thenReturn(List.of());

        service.obtenerEstadisticas(principal(1, "admin"));

        verify(cotizacionRepo).count();
        verify(cotizacionRepo, never()).countByUsuario_IdUsuario(any());
    }

    @Test
    void losClientesCompartidosSeCuentanParaTodosLosRoles() {
        when(clienteRepo.count()).thenReturn(12L);
        when(cotizacionRepo.countByUsuario_IdUsuario(42)).thenReturn(0L);
        when(cotizacionRepo.countCotizacionesMesActualPorUsuario(42)).thenReturn(0L);
        when(detalleRepo.sumPrecioSugeridoPorUsuario(42)).thenReturn(0.0);
        when(detalleRepo.avgPrecioSugeridoPorUsuario(42)).thenReturn(0.0);
        when(cotizacionRepo.getEvolucionUltimos6MesesPorUsuario(42)).thenReturn(List.of());
        when(detalleRepo.getDistribucionPorFamiliaPorUsuario(42)).thenReturn(List.of());
        when(cotizacionRepo.findTop5ByUsuario_IdUsuarioOrderByIdCotizacionDesc(42)).thenReturn(List.of());

        DashboardStatsDTO stats = service.obtenerEstadisticas(principal(42, "ASESOR"));

        assertEquals(12L, stats.getTotalClientes());
        verify(clienteRepo).count();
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
