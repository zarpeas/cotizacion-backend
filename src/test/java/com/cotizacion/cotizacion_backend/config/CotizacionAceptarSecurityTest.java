package com.cotizacion.cotizacion_backend.config;

import com.cotizacion.cotizacion_backend.controller.CotizacionController;
import com.cotizacion.cotizacion_backend.entity.Usuario;
import com.cotizacion.cotizacion_backend.security.AppUserPrincipal;
import com.cotizacion.cotizacion_backend.service.CotizacionService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * La lista de cotizaciones le muestra el boton Aceptar al asesor y el servicio escribe
 * "Aprobada por el asesor comercial" (CotizacionComandoService.aceptar), pero la regla de
 * seguridad solo lo permitia a ADMIN: el asesor recibia 403 en /api/cotizacion/{id}/aceptar.
 */
@WebMvcTest(controllers = CotizacionController.class)
@Import(SecurityConfig.class)
class CotizacionAceptarSecurityTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private CotizacionService cotizacionService;
    @MockitoBean private UserDetailsService userDetailsService;

    @Test
    void anonymousCannotAcceptAQuote() throws Exception {
        mockMvc.perform(patch("/api/cotizacion/137/aceptar").with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void asesorCanAcceptAQuote() throws Exception {
        mockMvc.perform(patch("/api/cotizacion/137/aceptar")
                        .with(csrf())
                        .with(authentication(autenticacion(42, "ASESOR"))))
                .andExpect(status().isOk());

        // El principal tiene que llegar al servicio: de ahi sale el usuario que queda asignado.
        verify(cotizacionService).aceptarCotizacion(eq(137), argThat(p -> p != null
                && Integer.valueOf(42).equals(p.getIdUsuario())));
    }

    @Test
    void otroRolAutenticadoNoPuedeAceptar() throws Exception {
        mockMvc.perform(patch("/api/cotizacion/137/aceptar")
                        .with(csrf())
                        .with(authentication(autenticacion(7, "USUARIO"))))
                .andExpect(status().isForbidden());

        verify(cotizacionService, never()).aceptarCotizacion(any(), any());
    }

    @Test
    void aceptarSinCsrfSigueBloqueado() throws Exception {
        mockMvc.perform(patch("/api/cotizacion/137/aceptar")
                        .with(authentication(autenticacion(42, "ASESOR"))))
                .andExpect(status().isForbidden());

        verify(cotizacionService, never()).aceptarCotizacion(any(), any());
    }

    @Test
    void adminCanAcceptAQuote() throws Exception {
        mockMvc.perform(patch("/api/cotizacion/137/aceptar")
                        .with(csrf())
                        .with(authentication(autenticacion(1, "ADMIN"))))
                .andExpect(status().isOk());

        verify(cotizacionService).aceptarCotizacion(eq(137), argThat(p -> p != null
                && Integer.valueOf(1).equals(p.getIdUsuario())));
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
