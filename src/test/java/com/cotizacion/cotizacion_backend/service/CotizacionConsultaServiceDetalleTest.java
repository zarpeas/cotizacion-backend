package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.CotizacionDetalleDTO;
import com.cotizacion.cotizacion_backend.entity.Cotizacion;
import com.cotizacion.cotizacion_backend.entity.CotizacionDetalle;
import com.cotizacion.cotizacion_backend.repository.ColorRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionDetalleRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
import com.cotizacion.cotizacion_backend.repository.EspesorRepository;
import com.cotizacion.cotizacion_backend.repository.TipoPuertaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CotizacionConsultaServiceDetalleTest {

    @Mock private CotizacionRepository cotizacionRepo;
    @Mock private CotizacionDetalleRepository detalleRepo;
    @Mock private EspesorRepository espesorRepo;
    @Mock private ColorRepository colorRepo;
    @Mock private TipoPuertaRepository tipoPuertaRepo;

    @InjectMocks private CotizacionConsultaService service;

    @Test
    void exponeUnitarioYTotalEnElDetalle() {
        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setIdCotizacion(3);
        CotizacionDetalle detalle = CotizacionDetalle.builder()
                .cantidad(12)
                .costoFabricacionUni(new BigDecimal("100000"))
                .costoFabricacion(new BigDecimal("1200000"))
                .build();
        when(cotizacionRepo.findById(3)).thenReturn(Optional.of(cotizacion));
        when(detalleRepo.findByCotizacion_IdCotizacion(3)).thenReturn(List.of(detalle));

        CotizacionDetalleDTO dto = service.obtenerCotizacionDetalle(3);

        assertEquals(0, new BigDecimal("100000").compareTo(dto.getCostoFabricacionUni()));
        assertEquals(0, new BigDecimal("1200000").compareTo(dto.getCostoFabricacion()));
    }
}
