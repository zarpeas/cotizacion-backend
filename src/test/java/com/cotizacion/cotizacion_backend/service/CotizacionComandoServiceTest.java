package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.CotizacionReestimacionDTO;
import com.cotizacion.cotizacion_backend.entity.Cotizacion;
import com.cotizacion.cotizacion_backend.entity.CotizacionDetalle;
import com.cotizacion.cotizacion_backend.repository.CotizacionDetalleRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
import com.cotizacion.cotizacion_backend.repository.ReglasMarkupRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CotizacionComandoServiceTest {

    @Mock private CotizacionRepository cotizacionRepo;
    @Mock private CotizacionDetalleRepository detalleRepo;
    @Mock private ReglasMarkupRepository reglasMarkupRepo;
    @Mock private CotizacionConsultaService consulta;

    @InjectMocks private CotizacionComandoService service;

    @Test
    void reestimarConservaElCostoOriginalEnCostoFabricacionUni() {
        CotizacionDetalle detalle = detalle("100000", null);
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(cotizacionPendiente()));
        when(detalleRepo.findByCotizacion_IdCotizacion(1)).thenReturn(List.of(detalle));
        when(detalleRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.reestimar(1, reestimacion("150000"));

        assertEquals(0, new BigDecimal("100000").compareTo(detalle.getCostoFabricacionUni()));
        assertEquals(0, new BigDecimal("150000").compareTo(detalle.getCostoFabricacion()));
    }

    @Test
    void reestimarNoPisaElOriginalEnUnaSegundaEdicion() {
        CotizacionDetalle detalle = detalle("150000", "100000");
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(cotizacionPendiente()));
        when(detalleRepo.findByCotizacion_IdCotizacion(1)).thenReturn(List.of(detalle));
        when(detalleRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.reestimar(1, reestimacion("200000"));

        assertEquals(0, new BigDecimal("100000").compareTo(detalle.getCostoFabricacionUni()));
        assertEquals(0, new BigDecimal("200000").compareTo(detalle.getCostoFabricacion()));
    }

    @Test
    void reestimarSinCostoPrevioNoInventaUnOriginal() {
        CotizacionDetalle detalle = detalle(null, null);
        when(cotizacionRepo.findById(1)).thenReturn(Optional.of(cotizacionPendiente()));
        when(detalleRepo.findByCotizacion_IdCotizacion(1)).thenReturn(List.of(detalle));
        when(detalleRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.reestimar(1, reestimacion("90000"));

        assertNull(detalle.getCostoFabricacionUni());
        assertEquals(0, new BigDecimal("90000").compareTo(detalle.getCostoFabricacion()));
    }

    private CotizacionDetalle detalle(String costoFabricacion, String costoUni) {
        CotizacionDetalle detalle = new CotizacionDetalle();
        detalle.setCostoFabricacion(costoFabricacion == null ? null : new BigDecimal(costoFabricacion));
        detalle.setCostoFabricacionUni(costoUni == null ? null : new BigDecimal(costoUni));
        detalle.setMarkupAplicado(new BigDecimal("3.50"));
        detalle.setCantidad(1);
        return detalle;
    }

    private Cotizacion cotizacionPendiente() {
        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setIdCotizacion(1);
        cotizacion.setEstado("Pendiente");
        return cotizacion;
    }

    private CotizacionReestimacionDTO reestimacion(String costo) {
        CotizacionReestimacionDTO dto = new CotizacionReestimacionDTO();
        dto.setCostoFabricacion(new BigDecimal(costo));
        return dto;
    }
}
