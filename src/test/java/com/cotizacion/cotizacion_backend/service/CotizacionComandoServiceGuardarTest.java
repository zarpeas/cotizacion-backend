package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.CotizacionDetalleDTO;
import com.cotizacion.cotizacion_backend.dto.CotizacionReestimacionDTO;
import com.cotizacion.cotizacion_backend.dto.CotizacionResponseDTO;
import com.cotizacion.cotizacion_backend.dto.MuebleInputDTO;
import com.cotizacion.cotizacion_backend.dto.PrediccionResponseDTO;
import com.cotizacion.cotizacion_backend.entity.Cliente;
import com.cotizacion.cotizacion_backend.entity.Cotizacion;
import com.cotizacion.cotizacion_backend.entity.CotizacionDetalle;
import com.cotizacion.cotizacion_backend.entity.HistorialEstadosCotizacion;
import com.cotizacion.cotizacion_backend.entity.HistorialEstadosCotizacion.EstadoCotizacion;
import com.cotizacion.cotizacion_backend.entity.ReglasMarkup;
import com.cotizacion.cotizacion_backend.entity.Usuario;
import com.cotizacion.cotizacion_backend.repository.ClienteRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionDetalleRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
import com.cotizacion.cotizacion_backend.repository.HistorialEstadosCotizacionRepository;
import com.cotizacion.cotizacion_backend.repository.ReglasMarkupRepository;
import com.cotizacion.cotizacion_backend.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CotizacionComandoServiceGuardarTest {

    @Mock private CotizacionCalculoService calculo;
    @Mock private CotizacionConsultaService consulta;
    @Mock private CotizacionRepository cotizacionRepo;
    @Mock private CotizacionDetalleRepository detalleRepo;
    @Mock private ClienteRepository clienteRepo;
    @Mock private UsuarioRepository usuarioRepo;
    @Mock private HistorialEstadosCotizacionRepository historialRepo;
    @Mock private ReglasMarkupRepository reglasMarkupRepo;

    @InjectMocks private CotizacionComandoService service;

    @Test
    void ignoraLosValoresDeCostoYPrecioQueEnviaElWizard() {
        MuebleInputDTO input = inputBase();
        input.setCostoFabricacionUnitario(BigDecimal.valueOf(1));
        input.setPrecioVentaSugerido(BigDecimal.valueOf(1));

        CotizacionCalculoService.Resultado resultado = prepararCalculo();
        CotizacionResponseDTO respuesta = service.guardar(input, 1, 2, resultado);

        CotizacionDetalle guardado = detalleGuardado();
        assertEquals(0, BigDecimal.valueOf(100000).compareTo(guardado.getCostoFabricacionUni()));
        // La creación solo persiste el unitario; el total queda vacío.
        assertNull(guardado.getCostoFabricacion());
        // El precio sugerido es unitario × markup: no interviene la cantidad.
        assertEquals(0, BigDecimal.valueOf(250000).compareTo(guardado.getPrecioVentaSugerido()));
        assertEquals(0, BigDecimal.valueOf(100000).compareTo(respuesta.getCostoFabricacionUnitario()));
        verify(calculo, never()).calcular(any(), anyBoolean());
    }

    @Test
    void guardaLosValoresDelServidorCuandoElClienteNoEnviaPrecios() {
        MuebleInputDTO input = inputBase();
        input.setCostoFabricacionUnitario(BigDecimal.valueOf(100000));
        input.setPrecioVentaSugerido(BigDecimal.valueOf(250000));

        CotizacionCalculoService.Resultado resultado = prepararCalculo();
        service.guardar(input, 1, 2, resultado);

        CotizacionDetalle guardado = detalleGuardado();
        assertEquals(0, BigDecimal.valueOf(100000).compareTo(guardado.getCostoFabricacionUni()));
        assertNull(guardado.getCostoFabricacion());
        assertEquals(0, BigDecimal.valueOf(250000).compareTo(guardado.getPrecioVentaSugerido()));
        verify(calculo, never()).calcular(any(), anyBoolean());
    }

    @Test
    void guardaUnitarioYTotalAlActualizar() {
        MuebleInputDTO input = inputBase();
        CotizacionDetalle detalle = new CotizacionDetalle();
        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setEstado("Pendiente");
        CotizacionCalculoService.Resultado resultado = resultadoUnitario();

        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(cotizacion));
        when(detalleRepo.findByCotizacion_IdCotizacion(1)).thenReturn(List.of(detalle));
        when(calculo.calcular(input, false)).thenReturn(resultado);
        when(calculo.respuesta(resultado)).thenReturn(CotizacionResponseDTO.builder().build());
        when(usuarioRepo.findById(2L)).thenReturn(Optional.of(usuario(2)));

        service.actualizar(1, input, 2);

        assertEquals(2, cotizacion.getUsuario().getIdUsuario());

        assertEquals(0, BigDecimal.valueOf(100000).compareTo(detalle.getCostoFabricacionUni()));
        assertEquals(0, BigDecimal.valueOf(1200000).compareTo(detalle.getCostoFabricacion()));
        // El precio es unitario × markup, sin multiplicar por la cantidad (12).
        assertEquals(0, BigDecimal.valueOf(250000).compareTo(detalle.getPrecioVentaSugerido()));

        HistorialEstadosCotizacion historial = historialGuardado();
        assertEquals(EstadoCotizacion.Pendiente, historial.getEstadoAnterior());
        assertEquals(EstadoCotizacion.Pendiente, historial.getEstadoNuevo());
        assertEquals(2, historial.getUsuario().getIdUsuario());
    }

    @Test
    void reestimaGuardandoElNuevoMontoYConservandoElMlHistorico() {
        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setEstado("Pendiente");
        CotizacionDetalle detalle = CotizacionDetalle.builder()
                .cantidad(3)
                .markupAplicado(new BigDecimal("2.00"))
                .costoFabricacionUni(new BigDecimal("95000"))
                .costoFabricacion(new BigDecimal("285000"))
                .build();
        CotizacionReestimacionDTO input = new CotizacionReestimacionDTO();
        input.setCostoFabricacion(new BigDecimal("110000"));

        when(cotizacionRepo.findById(7)).thenReturn(Optional.of(cotizacion));
        when(detalleRepo.findByCotizacion_IdCotizacion(7)).thenReturn(List.of(detalle));
        when(consulta.obtenerCotizacionDetalle(7)).thenReturn(CotizacionDetalleDTO.builder().build());
        when(usuarioRepo.findById(2L)).thenReturn(Optional.of(usuario(2)));

        service.reestimar(7, input, 2);

        assertEquals(2, cotizacion.getUsuario().getIdUsuario());

        // El monto editado (unitario) reemplaza costo_fabricacion...
        assertEquals(0, BigDecimal.valueOf(110000).compareTo(detalle.getCostoFabricacion()));
        // ...y el estimado ML original queda como histórico en costo_fabricacion_uni.
        assertEquals(0, BigDecimal.valueOf(95000).compareTo(detalle.getCostoFabricacionUni()));
        // El precio se recalcula con el monto editado × markup, sin la cantidad.
        assertEquals(0, BigDecimal.valueOf(220000).compareTo(detalle.getPrecioVentaSugerido()));

        HistorialEstadosCotizacion historial = historialGuardado();
        assertEquals(EstadoCotizacion.Pendiente, historial.getEstadoAnterior());
        assertEquals(EstadoCotizacion.Pendiente, historial.getEstadoNuevo());
        assertEquals(2, historial.getUsuario().getIdUsuario());
    }

    @Test
    void guardaPrecioSugeridoSinMultiplicarPorCantidad() {
        MuebleInputDTO input = inputBase();
        input.setCantidad(3);
        CotizacionCalculoService.Resultado resultado = prepararCalculo();

        CotizacionResponseDTO respuesta = service.guardar(input, 1, 2, resultado);

        assertEquals(0, BigDecimal.valueOf(250000).compareTo(detalleGuardado().getPrecioVentaSugerido()));
        assertEquals(0, BigDecimal.valueOf(250000).compareTo(respuesta.getPrecioVentaSugerido()));
    }

    @Test
    void guardaCantidadCeroDejandoElCostoTotalVacio() {
        MuebleInputDTO input = inputBase();
        input.setCantidad(0);
        CotizacionCalculoService.Resultado resultado = prepararCalculo();

        service.guardar(input, 1, 2, resultado);

        CotizacionDetalle guardado = detalleGuardado();
        assertNull(guardado.getCostoFabricacion());
        assertEquals(0, BigDecimal.valueOf(100000).compareTo(guardado.getCostoFabricacionUni()));
    }

    @Test
    void guardaCantidadNegativaConservaElComportamientoPrevio() {
        MuebleInputDTO input = inputBase();
        input.setCantidad(-3);
        CotizacionCalculoService.Resultado resultado = prepararCalculo();

        service.guardar(input, 1, 2, resultado);

        CotizacionDetalle guardado = detalleGuardado();
        assertNull(guardado.getCostoFabricacion());
        assertEquals(0, BigDecimal.valueOf(100000).compareTo(guardado.getCostoFabricacionUni()));
    }

    @Test
    void reestimaConCantidadNulaGuardaUnitario() {
        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setEstado("Pendiente");
        CotizacionDetalle detalle = CotizacionDetalle.builder()
                .markupAplicado(new BigDecimal("2.00"))
                .build();
        CotizacionReestimacionDTO input = new CotizacionReestimacionDTO();
        input.setCostoFabricacion(new BigDecimal("110000.49"));

        when(cotizacionRepo.findById(8)).thenReturn(Optional.of(cotizacion));
        when(detalleRepo.findByCotizacion_IdCotizacion(8)).thenReturn(List.of(detalle));
        when(consulta.obtenerCotizacionDetalle(8)).thenReturn(CotizacionDetalleDTO.builder().build());
        when(usuarioRepo.findById(2L)).thenReturn(Optional.of(usuario(2)));

        service.reestimar(8, input, 2);

        assertEquals(2, cotizacion.getUsuario().getIdUsuario());

        // Sin monto ML previo, el histórico queda nulo y el monto editado va a costo_fabricacion.
        assertNull(detalle.getCostoFabricacionUni());
        assertEquals(0, new BigDecimal("110000").compareTo(detalle.getCostoFabricacion()));
        assertEquals(0, new BigDecimal("220000").compareTo(detalle.getPrecioVentaSugerido()));
    }

    private MuebleInputDTO inputBase() {
        MuebleInputDTO input = new MuebleInputDTO();
        input.setCodigoFamilia("Familia prueba");
        input.setIdCategoriaProducto(1);
        input.setIdBase(1);
        input.setIdCerradura(1);
        input.setIdTipoPuerta(1);
        input.setIdEspesor(1);
        input.setAlto(180.0);
        input.setAncho(90.0);
        input.setFondo(50.0);
        input.setCantidad(12);
        input.setCantidadBandejas(0);
        input.setTechoInclinado(false);
        return input;
    }

    private CotizacionCalculoService.Resultado prepararCalculo() {
        CotizacionCalculoService.Resultado resultado = resultadoUnitario();

        when(calculo.respuesta(resultado)).thenReturn(CotizacionResponseDTO.builder().build());
        when(clienteRepo.findById(1L)).thenReturn(Optional.of(new Cliente()));
        when(usuarioRepo.findById(2L)).thenReturn(Optional.of(usuario(2)));
        when(cotizacionRepo.findMaxCorrelativoPorPrefijo(anyString())).thenReturn(0L);
        when(cotizacionRepo.save(any(Cotizacion.class))).thenAnswer(inv -> inv.getArgument(0));
        return resultado;
    }

    private CotizacionCalculoService.Resultado resultadoUnitario() {
        ReglasMarkup regla = ReglasMarkup.builder()
                .idReglasMarkup(1)
                .markup(new BigDecimal("2.50"))
                .build();
        PrediccionResponseDTO prediccion = PrediccionResponseDTO.builder()
                .costoFabricacionUnitario(BigDecimal.valueOf(100000))
                .mapeEsperadoPct(BigDecimal.valueOf(12.5))
                .mapeMedianaPct(BigDecimal.valueOf(11.8))
                .modelo("regresion")
                .build();
        return new CotizacionCalculoService.Resultado(
                null, null, null, null, null, regla, prediccion, 0, 1,
                BigDecimal.valueOf(100000), BigDecimal.valueOf(250000));
    }

    private CotizacionDetalle detalleGuardado() {
        ArgumentCaptor<CotizacionDetalle> captor = ArgumentCaptor.forClass(CotizacionDetalle.class);
        verify(detalleRepo).save(captor.capture());
        return captor.getValue();
    }

    private Usuario usuario(Integer id) {
        return Usuario.builder().idUsuario(id).username("usuario-" + id).build();
    }

    private HistorialEstadosCotizacion historialGuardado() {
        ArgumentCaptor<HistorialEstadosCotizacion> captor =
                ArgumentCaptor.forClass(HistorialEstadosCotizacion.class);
        verify(historialRepo).save(captor.capture());
        return captor.getValue();
    }
}
