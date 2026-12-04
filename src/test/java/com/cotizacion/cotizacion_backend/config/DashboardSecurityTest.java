package com.cotizacion.cotizacion_backend.config;

import com.cotizacion.cotizacion_backend.controller.DashboardController;
import com.cotizacion.cotizacion_backend.dto.DashboardStatsDTO;
import com.cotizacion.cotizacion_backend.entity.Usuario;
import com.cotizacion.cotizacion_backend.security.AppUserPrincipal;
import com.cotizacion.cotizacion_backend.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DashboardController.class)
@Import(SecurityConfig.class)
class DashboardSecurityTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private DashboardService dashboardService;
    @MockitoBean private UserDetailsService userDetailsService;

    @Test
    void anonymousCannotLoadDashboard() throws Exception {
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void asesorCanLoadDashboard() throws Exception {
        when(dashboardService.obtenerEstadisticas(any())).thenReturn(DashboardStatsDTO.builder().build());

        mockMvc.perform(get("/api/dashboard/stats").with(authentication(autenticacion(42, "ASESOR"))))
                .andExpect(status().isOk());

        // El principal tiene que llegar al servicio: sin el, el scoping por rol se pierde.
        verify(dashboardService).obtenerEstadisticas(argThat(p -> p != null
                && Integer.valueOf(42).equals(p.getIdUsuario())
                && "ASESOR".equals(p.getRol())));
    }

    @Test
    void adminCanLoadDashboard() throws Exception {
        when(dashboardService.obtenerEstadisticas(any())).thenReturn(DashboardStatsDTO.builder().build());

        mockMvc.perform(get("/api/dashboard/stats").with(authentication(autenticacion(1, "ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void rolAsesorEnMinusculasDesdeLaBaseCargaElDashboard() throws Exception {
        when(dashboardService.obtenerEstadisticas(any())).thenReturn(DashboardStatsDTO.builder().build());

        mockMvc.perform(get("/api/dashboard/stats").with(authentication(autenticacion(42, "asesor"))))
                .andExpect(status().isOk());
    }

    @Test
    void asesorSigueSinAccesoAReportes() throws Exception {
        mockMvc.perform(get("/api/reportes").with(authentication(autenticacion(42, "ASESOR"))))
                .andExpect(status().isForbidden());
    }

    private UsernamePasswordAuthenticationToken autenticacion(Integer id, String rol) {
        Usuario usuario = Usuario.builder()
                .idUsuario(id)
                .username("usuario-" + id)
                .passwordHash("hash")
                .nombres("Usuario")
                .apellidos("Prueba")
                .rol(rol)
                .estado(true)
                .build();
        AppUserPrincipal principal = new AppUserPrincipal(usuario);
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }
}
