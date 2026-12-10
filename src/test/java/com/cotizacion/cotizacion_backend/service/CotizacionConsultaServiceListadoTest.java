package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.entity.CategoriaProducto;
import com.cotizacion.cotizacion_backend.entity.Cliente;
import com.cotizacion.cotizacion_backend.entity.Cotizacion;
import com.cotizacion.cotizacion_backend.entity.CotizacionDetalle;
import com.cotizacion.cotizacion_backend.entity.Usuario;
import com.cotizacion.cotizacion_backend.repository.CotizacionDetalleRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
import com.cotizacion.cotizacion_backend.repository.ColorRepository;
import com.cotizacion.cotizacion_backend.repository.EspesorRepository;
import com.cotizacion.cotizacion_backend.repository.TipoPuertaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CotizacionConsultaServiceListadoTest {

    @Mock private CotizacionRepository cotizacionRepo;
    @Mock private CotizacionDetalleRepository detalleRepo;
    @Mock private EspesorRepository espesorRepo;
    @Mock private ColorRepository colorRepo;
    @Mock private TipoPuertaRepository tipoPuertaRepo;

    @InjectMocks private CotizacionConsultaService service;

    @Test
    void elListadoIncluyeElUsuarioAsignado() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(7);
        usuario.setNombres("Ana");
        usuario.setApellidos("Pérez");
        usuario.setUsername("aperez");

        Cliente cliente = new Cliente();
        cliente.setRazonSocial("Empresa X");

        CategoriaProducto categoria = new CategoriaProducto();
        categoria.setNombre("Lockers");

        CotizacionDetalle detalle = new CotizacionDetalle();
        detalle.setCategoriaProducto(categoria);
        detalle.setPrecioVentaSugerido(new BigDecimal("100000"));

        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setIdCotizacion(1);
        cotizacion.setNumeroCotizacion("COT-1");
        cotizacion.setCliente(cliente);
        cotizacion.setUsuario(usuario);
        cotizacion.setEstado("Pendiente");

        when(cotizacionRepo.buscarConFiltros(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(cotizacion)));
        when(detalleRepo.findByCotizacion_IdCotizacion(1)).thenReturn(List.of(detalle));

        var page = service.listarCotizaciones(null, null, PageRequest.of(0, 10));
        var dto = page.getContent().get(0);

        assertEquals(7, dto.getIdUsuario());
        assertEquals("Ana Pérez", dto.getUsuarioNombre());
        assertEquals("Empresa X", dto.getClienteNombre());
        assertEquals("Lockers", dto.getProductoFamilia());
        assertEquals(0, new BigDecimal("100000").compareTo(dto.getMontoTotal()));
    }

    @Test
    void elListadoSinUsuarioNoFalla() {
        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setIdCotizacion(2);
        cotizacion.setEstado("Pendiente");

        when(cotizacionRepo.buscarConFiltros(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(cotizacion)));
        when(detalleRepo.findByCotizacion_IdCotizacion(2)).thenReturn(List.of());

        var page = service.listarCotizaciones(null, null, PageRequest.of(0, 10));
        var dto = page.getContent().get(0);

        assertNull(dto.getIdUsuario());
        assertNull(dto.getUsuarioNombre());
    }
}
