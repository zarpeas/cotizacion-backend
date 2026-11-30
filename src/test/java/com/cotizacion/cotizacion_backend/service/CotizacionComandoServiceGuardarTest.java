package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.CotizacionResponseDTO;
import com.cotizacion.cotizacion_backend.dto.MuebleInputDTO;
import com.cotizacion.cotizacion_backend.dto.PrediccionResponseDTO;
import com.cotizacion.cotizacion_backend.entity.Cliente;
import com.cotizacion.cotizacion_backend.entity.Cotizacion;
import com.cotizacion.cotizacion_backend.entity.CotizacionDetalle;
import com.cotizacion.cotizacion_backend.entity.ReglasMarkup;
import com.cotizacion.cotizacion_backend.entity.Usuario;
import com.cotizacion.cotizacion_backend.repository.ClienteRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionDetalleRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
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
    @Mock private ReglasMarkupRepository reglasMarkupRepo;

    @InjectMocks private CotizacionComandoService service;

    @Test
    void ignoraLosValoresDeCostoYPrecioQueEnviaElWizard() {
        MuebleInputDTO input = inputBase();
        input.setCostoFabricacionUnitario(BigDecimal.valueOf(1));
        input.setCostoFabricacionTotal(BigDecimal.valueOf(1));
        input.setPrecioVentaSugerido(BigDecimal.valueOf(1));

        CotizacionCalculoService.Resultado resultado = prepararCalculo();
        service.guardar(input, 1, 2, resultado);

        CotizacionDetalle guardado = detalleGuardado();
        assertEquals(0, BigDecimal.valueOf(100000).compareTo(guardado.getCostoFabricacion()));
        assertEquals(0, BigDecimal.valueOf(250000).compareTo(guardado.getPrecioVentaSugerido()));
        verify(calculo, never()).calcular(any(), anyBoolean());
    }

    @Test
    void calculaLosTotalesCuandoElClienteNoEnviaElCostoTotal() {
        MuebleInputDTO input = inputBase();
        input.setCostoFabricacionUnitario(BigDecimal.valueOf(100000));
        input.setPrecioVentaSugerido(BigDecimal.valueOf(250000));

        CotizacionCalculoService.Resultado resultado = prepararCalculo();
        service.guardar(input, 1, 2, resultado);

        CotizacionDetalle guardado = detalleGuardado();
        assertEquals(0, BigDecimal.valueOf(100000).compareTo(guardado.getCostoFabricacion()));
        assertEquals(0, BigDecimal.valueOf(250000).compareTo(guardado.getPrecioVentaSugerido()));
        verify(calculo, never()).calcular(any(), anyBoolean());
    }

    @Test
    void guardaValoresUnitariosAlActualizar() {
        MuebleInputDTO input = inputBase();
        CotizacionDetalle detalle = new CotizacionDetalle();
        CotizacionCalculoService.Resultado resultado = resultadoUnitario();

        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(new Cotizacion()));
        when(detalleRepo.findByCotizacion_IdCotizacion(1)).thenReturn(List.of(detalle));
        when(calculo.calcular(input, false)).thenReturn(resultado);
        when(calculo.respuesta(resultado)).thenReturn(CotizacionResponseDTO.builder().build());

        service.actualizar(1, input);

        assertEquals(0, BigDecimal.valueOf(100000).compareTo(detalle.getCostoFabricacion()));
        assertEquals(0, BigDecimal.valueOf(250000).compareTo(detalle.getPrecioVentaSugerido()));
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
        when(usuarioRepo.findById(2L)).thenReturn(Optional.of(new Usuario()));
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
}
