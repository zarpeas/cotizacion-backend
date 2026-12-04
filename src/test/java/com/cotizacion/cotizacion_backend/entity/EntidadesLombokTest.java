package com.cotizacion.cotizacion_backend.entity;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntidadesLombokTest {

    private static Cotizacion cotizacionDe(Cliente cliente, Usuario usuario, String numero) {
        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setNumeroCotizacion(numero);
        cotizacion.setCliente(cliente);
        cotizacion.setUsuario(usuario);
        return cotizacion;
    }

    private static Cliente clienteEnCiclo(String razonSocial, Integer id, Cotizacion... cotizaciones) {
        Cliente cliente = new Cliente();
        cliente.setIdCliente(id);
        cliente.setRazonSocial(razonSocial);
        cliente.setCotizaciones(new ArrayList<>(List.of(cotizaciones)));
        for (Cotizacion cotizacion : cotizaciones) {
            cotizacion.setCliente(cliente);
        }
        return cliente;
    }

    private static Usuario usuarioEnCiclo(String username, Cotizacion... cotizaciones) {
        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPasswordHash("$2a$10$hashSecretoQueNoDebeSalirEnUnLog");
        usuario.setCotizaciones(new ArrayList<>(List.of(cotizaciones)));
        for (Cotizacion cotizacion : cotizaciones) {
            cotizacion.setUsuario(usuario);
        }
        return usuario;
    }

    @Test
    void elToStringDelClienteNoDesbordaLaPilaNiDesciendeALasCotizaciones() {
        Cotizacion cotizacion = cotizacionDe(null, null, "COT-0001");
        Cliente cliente = clienteEnCiclo("Muebles Sur", 1, cotizacion);

        String texto = assertDoesNotThrow(cliente::toString);

        assertTrue(texto.contains("Muebles Sur"), "el toString debe seguir siendo util: " + texto);
        assertFalse(texto.contains("COT-0001"), "no debe recorrer la coleccion de cotizaciones: " + texto);
    }

    @Test
    void elToStringDelUsuarioNoDesbordaLaPilaNiExponeElHashDeLaContrasena() {
        Cotizacion cotizacion = cotizacionDe(null, null, "COT-0002");
        Usuario usuario = usuarioEnCiclo("asesor", cotizacion);

        String texto = assertDoesNotThrow(usuario::toString);

        assertTrue(texto.contains("asesor"), "el toString debe seguir siendo util: " + texto);
        assertFalse(texto.toLowerCase().contains("password"), "no debe nombrar el campo del hash: " + texto);
        assertFalse(texto.contains("hashSecretoQueNoDebeSalirEnUnLog"), "no debe filtrar el hash: " + texto);
    }

    @Test
    void elToStringDelDetalleNoDesbordaLaPila() {
        Cotizacion cotizacion = cotizacionDe(null, null, "COT-0003");
        clienteEnCiclo("Cliente del detalle", 2, cotizacion);

        CotizacionDetalle detalle = new CotizacionDetalle();
        detalle.setCotizacion(cotizacion);

        assertDoesNotThrow(detalle::toString);
    }

    @Test
    void elToStringDelHistorialDeEstadosNoDesbordaLaPila() {
        Cotizacion cotizacion = cotizacionDe(null, null, "COT-0004");
        Usuario usuario = usuarioEnCiclo("asesor-historial", cotizacion);
        cotizacion.setUsuario(usuario);

        HistorialEstadosCotizacion historial = new HistorialEstadosCotizacion();
        historial.setCotizacion(cotizacion);
        historial.setUsuario(usuario);

        assertDoesNotThrow(historial::toString);
    }

    @Test
    void laIgualdadUsaElIdYNoRecorreLasColecciones() {
        Cliente primero = clienteEnCiclo("Muebles Sur", 7, cotizacionDe(null, null, "COT-0005"));
        Cliente segundo = clienteEnCiclo("Otro nombre", 7, cotizacionDe(null, null, "COT-0006"));
        Cliente distinto = clienteEnCiclo("Muebles Sur", 8);

        Boolean iguales = assertDoesNotThrow(() -> primero.equals(segundo));

        assertTrue(iguales, "dos entidades con el mismo id son la misma fila");
        assertNotEquals(primero, distinto);
    }

    @Test
    void elHashCodeNoDependeDeCamposMutables() {
        Cliente cliente = clienteEnCiclo("Muebles Sur", 9);

        int hashAntes = cliente.hashCode();
        cliente.setRazonSocial("Muebles Sur Renombrado");

        assertEquals(hashAntes, cliente.hashCode(), "mutar un campo no debe cambiar el hash de la entidad");
    }
}
