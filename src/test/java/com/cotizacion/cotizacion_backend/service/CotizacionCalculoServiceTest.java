package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.MuebleInputDTO;
import com.cotizacion.cotizacion_backend.dto.PrediccionRequestDTO;
import com.cotizacion.cotizacion_backend.dto.PrediccionResponseDTO;
import com.cotizacion.cotizacion_backend.entity.Base;
import com.cotizacion.cotizacion_backend.entity.CategoriaProducto;
import com.cotizacion.cotizacion_backend.entity.Cerradura;
import com.cotizacion.cotizacion_backend.entity.Espesor;
import com.cotizacion.cotizacion_backend.entity.ReglasMarkup;
import com.cotizacion.cotizacion_backend.entity.TipoPuerta;
import com.cotizacion.cotizacion_backend.repository.BaseRepository;
import com.cotizacion.cotizacion_backend.repository.CategoriaProductoRepository;
import com.cotizacion.cotizacion_backend.repository.CerraduraRepository;
import com.cotizacion.cotizacion_backend.repository.EspesorRepository;
import com.cotizacion.cotizacion_backend.repository.ReglasMarkupRepository;
import com.cotizacion.cotizacion_backend.repository.TipoPuertaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CotizacionCalculoServiceTest {

    @Mock private MLClientService mlClientService;
    @Mock private BaseRepository baseRepo;
    @Mock private CerraduraRepository cerraduraRepo;
    @Mock private CategoriaProductoRepository categoriaRepo;
    @Mock private TipoPuertaRepository tipoPuertaRepo;
    @Mock private EspesorRepository espesorRepo;
    @Mock private ReglasMarkupRepository reglasMarkupRepo;

    @InjectMocks private CotizacionCalculoService service;

    @Test
    void calculaElPrecioSugeridoDesdeElCostoYaRedondeado() {
        MuebleInputDTO input = new MuebleInputDTO();
        input.setIdCategoriaProducto(1);
        input.setIdBase(1);
        input.setIdCerradura(1);
        input.setIdTipoPuerta(1);
        input.setIdEspesor(1);
        input.setAlto(180.0);
        input.setAncho(80.0);
        input.setFondo(40.0);
        input.setCantidad(1);
        input.setCantidadPuertas(1);

        CategoriaProducto categoria = new CategoriaProducto();
        categoria.setNombre("Locker");
        Base base = new Base();
        base.setNombre("Zocalo");
        Cerradura cerradura = new Cerradura();
        cerradura.setNombre("Cerradura");
        TipoPuerta tipoPuerta = new TipoPuerta();
        tipoPuerta.setNombre("Simple");
        Espesor espesor = new Espesor();
        espesor.setMilimetros(1.5);

        when(categoriaRepo.findById(1)).thenReturn(Optional.of(categoria));
        when(baseRepo.findById(1)).thenReturn(Optional.of(base));
        when(cerraduraRepo.findById(1)).thenReturn(Optional.of(cerradura));
        when(tipoPuertaRepo.findById(1)).thenReturn(Optional.of(tipoPuerta));
        when(espesorRepo.findById(1)).thenReturn(Optional.of(espesor));
        when(mlClientService.obtenerPrediccion(any(PrediccionRequestDTO.class)))
                .thenReturn(PrediccionResponseDTO.builder()
                        .costoFabricacionUnitario(new BigDecimal("100000.60"))
                        .build());
        when(reglasMarkupRepo.findReglaByCantidad(1)).thenReturn(Optional.of(
                ReglasMarkup.builder().markup(new BigDecimal("2.50")).build()));

        CotizacionCalculoService.Resultado resultado = service.calcular(input, false);

        assertEquals(0, new BigDecimal("100001").compareTo(resultado.costoFabricacion()));
        assertEquals(0, new BigDecimal("250003").compareTo(resultado.precioVentaSugerido()));
    }
}
